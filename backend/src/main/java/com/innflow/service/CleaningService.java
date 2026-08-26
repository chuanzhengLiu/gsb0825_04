package com.innflow.service;

import com.innflow.common.ApiException;
import com.innflow.common.AuthUser;
import com.innflow.entity.*;
import com.innflow.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class CleaningService {

    private static final List<String> OPEN_STATUSES = List.of("PENDING", "ASSIGNED", "IN_PROGRESS");
    private static final DateTimeFormatter NO_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final CleaningTaskRepository taskRepository;
    private final ChecklistItemRepository itemRepository;
    private final ChecklistTemplateRepository templateRepository;
    private final SysUserRepository userRepository;
    private final RoomService roomService;

    public CleaningService(CleaningTaskRepository taskRepository,
                           ChecklistItemRepository itemRepository,
                           ChecklistTemplateRepository templateRepository,
                           SysUserRepository userRepository,
                           RoomService roomService) {
        this.taskRepository = taskRepository;
        this.itemRepository = itemRepository;
        this.templateRepository = templateRepository;
        this.userRepository = userRepository;
        this.roomService = roomService;
    }

    /**
     * 订单创建/确认后，根据退房日期自动生成退客清洁任务，并按当日工作量自动分配保洁员。
     * 若该订单已存在未取消的任务则不重复生成。
     */
    @Transactional
    public CleaningTask generateForOrder(BookingOrder order) {
        List<CleaningTask> existing = taskRepository
                .findByOrderIdAndStatusNotOrderByTaskDateAsc(order.getId(), "CANCELLED");
        if (!existing.isEmpty()) {
            return existing.get(0);
        }
        CleaningTask task = new CleaningTask();
        task.setTaskNo(generateNo("CL"));
        task.setRoomId(order.getRoomId());
        task.setOrderId(order.getId());
        task.setTaskDate(order.getCheckOutDate());
        task.setStatus("PENDING");
        task.setPriority(0);
        task = taskRepository.save(task);
        instantiateChecklist(task);
        autoAssign(task);
        return taskRepository.save(task);
    }

    /**
     * 清洁任务自动分配算法：
     * 1) 候选人为所有在职保洁员；
     * 2) 优先分配任务当天有效任务数最少的保洁员（当日负载均衡）；
     * 3) 平局时比较其未完成任务总数；再平局取 ID 最小者，保证结果稳定。
     * @return 分配到的保洁员，无可用保洁员时返回 null（任务保持待分配）
     */
    public SysUser autoAssign(CleaningTask task) {
        List<SysUser> cleaners = userRepository.findByRoleAndActiveTrueOrderByIdAsc("CLEANER");
        if (cleaners.isEmpty()) {
            return null;
        }
        SysUser best = null;
        long bestDayLoad = Long.MAX_VALUE;
        long bestOpenLoad = Long.MAX_VALUE;
        for (SysUser c : cleaners) {
            long dayLoad = taskRepository.countByAssigneeIdAndTaskDateAndStatusNot(
                    c.getId(), task.getTaskDate(), "CANCELLED");
            long openLoad = taskRepository.countByAssigneeIdAndStatusIn(c.getId(), OPEN_STATUSES);
            if (dayLoad < bestDayLoad || (dayLoad == bestDayLoad && openLoad < bestOpenLoad)) {
                bestDayLoad = dayLoad;
                bestOpenLoad = openLoad;
                best = c;
            }
        }
        if (best != null) {
            task.setAssigneeId(best.getId());
            if ("PENDING".equals(task.getStatus())) {
                task.setStatus("ASSIGNED");
            }
        }
        return best;
    }

    /** 一键自动分配：把某天（默认今天）之前所有待分配任务自动派单。 */
    @Transactional
    public int autoAssignPending(LocalDate date) {
        LocalDate until = date == null ? LocalDate.now() : date;
        List<CleaningTask> tasks = taskRepository.findOpenTasksUntil(until);
        int count = 0;
        for (CleaningTask t : tasks) {
            if (t.getAssigneeId() == null && autoAssign(t) != null) {
                t.setUpdatedAt(LocalDateTime.now());
                taskRepository.save(t);
                count++;
            }
        }
        return count;
    }

    /**
     * 拖拽排班：修改任务日期和/或负责人（保洁员）。
     */
    @Transactional
    public CleaningTask reschedule(Long taskId, LocalDate newDate, Long assigneeId, AuthUser actor) {
        CleaningTask task = getTask(taskId);
        if ("DONE".equals(task.getStatus()) || "INSPECTED".equals(task.getStatus()) || "CANCELLED".equals(task.getStatus())) {
            throw ApiException.badRequest("已完成/已取消的任务不能调整排班");
        }
        if (newDate != null) {
            task.setTaskDate(newDate);
        }
        if (assigneeId != null) {
            SysUser cleaner = userRepository.findById(assigneeId)
                    .orElseThrow(() -> ApiException.notFound("保洁员不存在"));
            if (!"CLEANER".equals(cleaner.getRole())) {
                throw ApiException.badRequest("只能分配给保洁员");
            }
            task.setAssigneeId(assigneeId);
            if ("PENDING".equals(task.getStatus())) {
                task.setStatus("ASSIGNED");
            }
        }
        task.setUpdatedAt(LocalDateTime.now());
        return taskRepository.save(task);
    }

    /**
     * 任务状态流转。
     * PENDING/ASSIGNED -> IN_PROGRESS（保洁员开工）
     * IN_PROGRESS/ASSIGNED -> DONE（必检项全部勾选才可完成）
     * DONE -> INSPECTED（店长检查确认）
     * -> CANCELLED（仅店长）
     */
    @Transactional
    public CleaningTask changeStatus(Long taskId, String target, AuthUser actor) {
        CleaningTask task = getTask(taskId);
        if (actor.isCleaner()) {
            if (task.getAssigneeId() == null) {
                task.setAssigneeId(actor.id());
                if ("PENDING".equals(task.getStatus())) {
                    task.setStatus("ASSIGNED");
                }
            } else if (!task.getAssigneeId().equals(actor.id())) {
                throw ApiException.forbidden("只能处理分配给自己的清洁任务");
            }
        }
        switch (target) {
            case "IN_PROGRESS" -> {
                if (!"PENDING".equals(task.getStatus()) && !"ASSIGNED".equals(task.getStatus())) {
                    throw ApiException.badRequest("当前状态不能开始清洁");
                }
                task.setStatus("IN_PROGRESS");
            }
            case "DONE" -> {
                if (!"ASSIGNED".equals(task.getStatus()) && !"IN_PROGRESS".equals(task.getStatus())) {
                    throw ApiException.badRequest("当前状态不能完成清洁");
                }
                long missing = itemRepository.countByTaskIdAndRequiredTrueAndCheckedFalse(task.getId());
                if (missing > 0) {
                    throw ApiException.badRequest("还有 " + missing + " 项必检检查项未勾选，不能完成清洁");
                }
                task.setStatus("DONE");
                task.setFinishedAt(LocalDateTime.now());
            }
            case "INSPECTED" -> {
                if (!actor.isManager()) {
                    throw ApiException.forbidden("只有店长可以检查确认");
                }
                if (!"DONE".equals(task.getStatus())) {
                    throw ApiException.badRequest("只有已完成的任务可以检查确认");
                }
                task.setStatus("INSPECTED");
            }
            case "CANCELLED" -> {
                if (!actor.isManager()) {
                    throw ApiException.forbidden("只有店长可以取消任务");
                }
                task.setStatus("CANCELLED");
            }
            default -> throw ApiException.badRequest("不支持的目标状态: " + target);
        }
        task.setUpdatedAt(LocalDateTime.now());
        return taskRepository.save(task);
    }

    @Transactional
    public void cancelTasksForOrder(Long orderId) {
        List<CleaningTask> tasks = taskRepository
                .findByOrderIdAndStatusNotOrderByTaskDateAsc(orderId, "CANCELLED");
        for (CleaningTask t : tasks) {
            if ("PENDING".equals(t.getStatus()) || "ASSIGNED".equals(t.getStatus())) {
                t.setStatus("CANCELLED");
                t.setUpdatedAt(LocalDateTime.now());
                taskRepository.save(t);
            }
        }
    }

    @Transactional
    public CleaningTask createManual(Long roomId, LocalDate taskDate, Long assigneeId, Integer priority, String remark) {
        roomService.getRoom(roomId);
        CleaningTask task = new CleaningTask();
        task.setTaskNo(generateNo("CL"));
        task.setRoomId(roomId);
        task.setTaskDate(taskDate);
        task.setPriority(priority == null ? 0 : priority);
        task.setRemark(remark);
        task.setStatus("PENDING");
        task = taskRepository.save(task);
        instantiateChecklist(task);
        if (assigneeId != null) {
            reschedule(task.getId(), taskDate, assigneeId, null);
            task = getTask(task.getId());
        } else {
            autoAssign(task);
            task = taskRepository.save(task);
        }
        return task;
    }

    // ---------------- 检查清单 ----------------

    private void instantiateChecklist(CleaningTask task) {
        Room room = roomService.getRoom(task.getRoomId());
        List<ChecklistTemplate> templates = new ArrayList<>();
        templates.addAll(templateRepository.findByActiveTrueAndRoomTypeIdIsNullOrderBySortOrderAscIdAsc());
        templates.addAll(templateRepository
                .findByActiveTrueAndRoomTypeIdOrderBySortOrderAscIdAsc(room.getRoomTypeId()));
        for (ChecklistTemplate tpl : templates) {
            ChecklistItem item = new ChecklistItem();
            item.setTaskId(task.getId());
            item.setTemplateId(tpl.getId());
            item.setName(tpl.getName());
            item.setSortOrder(tpl.getSortOrder());
            item.setRequired(Boolean.TRUE.equals(tpl.getRequired()));
            item.setChecked(false);
            itemRepository.save(item);
        }
    }

    public List<ChecklistItem> getChecklist(Long taskId) {
        getTask(taskId);
        return itemRepository.findByTaskIdOrderBySortOrderAscIdAsc(taskId);
    }

    @Transactional
    public ChecklistItem toggleItem(Long itemId, boolean checked, String remark, AuthUser actor) {
        ChecklistItem item = itemRepository.findById(itemId)
                .orElseThrow(() -> ApiException.notFound("检查项不存在"));
        CleaningTask task = getTask(item.getTaskId());
        if (actor.isCleaner() && task.getAssigneeId() != null && !task.getAssigneeId().equals(actor.id())) {
            throw ApiException.forbidden("只能勾选自己任务的检查项");
        }
        item.setChecked(checked);
        item.setRemark(remark);
        item.setCheckedAt(checked ? LocalDateTime.now() : null);
        item.setCheckedBy(actor.id());
        return itemRepository.save(item);
    }

    // ---------------- 查询 ----------------

    public CleaningTask getTask(Long id) {
        return taskRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("清洁任务不存在: " + id));
    }

    public Map<String, Object> taskDetail(Long id) {
        CleaningTask t = getTask(id);
        return enrich(t, roomService.roomMap(), roomService.roomTypeMap(), userMap());
    }

    /**
     * 看板查询：返回 [from, to] 内的任务（含房间/负责人/清单进度）。
     * 保洁员只看自己的任务；店长可按 assigneeId 过滤。
     */
    public List<Map<String, Object>> listTasks(LocalDate from, LocalDate to, Long assigneeId,
                                               String status, AuthUser actor) {
        List<CleaningTask> tasks;
        if (actor.isCleaner()) {
            tasks = taskRepository.findByAssigneeIdAndTaskDateBetweenOrderByTaskDateAscIdAsc(actor.id(), from, to);
        } else if (assigneeId != null) {
            tasks = taskRepository.findByAssigneeIdAndTaskDateBetweenOrderByTaskDateAscIdAsc(assigneeId, from, to);
        } else {
            tasks = taskRepository.findByTaskDateBetweenOrderByTaskDateAscPriorityDescIdAsc(from, to);
        }
        Map<Long, Room> rooms = roomService.roomMap();
        Map<Long, RoomType> types = roomService.roomTypeMap();
        Map<Long, SysUser> users = userMap();
        List<Map<String, Object>> result = new ArrayList<>();
        for (CleaningTask t : tasks) {
            if (status != null && !status.isBlank() && !status.equals(t.getStatus())) {
                continue;
            }
            result.add(enrich(t, rooms, types, users));
        }
        return result;
    }

    public Map<String, Object> enrich(CleaningTask t, Map<Long, Room> rooms,
                                      Map<Long, RoomType> types, Map<Long, SysUser> users) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", t.getId());
        m.put("taskNo", t.getTaskNo());
        m.put("roomId", t.getRoomId());
        m.put("orderId", t.getOrderId());
        m.put("taskDate", t.getTaskDate());
        m.put("assigneeId", t.getAssigneeId());
        m.put("status", t.getStatus());
        m.put("priority", t.getPriority());
        m.put("remark", t.getRemark());
        m.put("finishedAt", t.getFinishedAt());
        m.put("createdAt", t.getCreatedAt());
        Room room = rooms.get(t.getRoomId());
        if (room != null) {
            m.put("roomNo", room.getRoomNo());
            m.put("roomName", room.getName());
            RoomType type = types.get(room.getRoomTypeId());
            m.put("roomType", type == null ? "" : type.getName());
        }
        SysUser assignee = t.getAssigneeId() == null ? null : users.get(t.getAssigneeId());
        m.put("assigneeName", assignee == null ? "未分配" : assignee.getRealName());
        long total = itemRepository.findByTaskIdOrderBySortOrderAscIdAsc(t.getId()).size();
        long done = itemRepository.countByTaskIdAndCheckedTrue(t.getId());
        m.put("checklistTotal", total);
        m.put("checklistDone", done);
        return m;
    }

    public Map<Long, SysUser> userMap() {
        Map<Long, SysUser> map = new HashMap<>();
        userRepository.findAll().forEach(u -> map.put(u.getId(), u));
        return map;
    }

    private String generateNo(String prefix) {
        return prefix + LocalDate.now().format(NO_FMT)
                + String.format("%04d", ThreadLocalRandom.current().nextInt(10000));
    }
}
