package com.innflow.service;

import com.innflow.domain.*;
import com.innflow.repository.ChecklistItemRepository;
import com.innflow.repository.CleanerRepository;
import com.innflow.repository.CleaningTaskRepository;
import com.innflow.web.NotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

/**
 * 清洁排班服务。
 * - 退房时自动生成清洁任务（清洁日 = 退房日）。
 * - 自动分配算法：在当日在职保洁员中，选择当日已分配任务数最少者（负载均衡）。
 * - 每个任务按房间固定检查项生成检查清单。
 */
@Service
public class CleaningService {

    /** 每间房固定的清洁检查项（README：每间房固定检查项）。 */
    private static final List<String> DEFAULT_CHECKLIST = List.of(
            "更换床单被套枕套",
            "清洁卫生间及马桶",
            "补充洗漱用品",
            "清洁地面并拖地",
            "清倒垃圾并换袋",
            "检查电器与开关是否正常",
            "补充饮用水与茶包"
    );

    private final CleaningTaskRepository taskRepository;
    private final CleanerRepository cleanerRepository;
    private final ChecklistItemRepository checklistItemRepository;

    public CleaningService(CleaningTaskRepository taskRepository,
                           CleanerRepository cleanerRepository,
                           ChecklistItemRepository checklistItemRepository) {
        this.taskRepository = taskRepository;
        this.cleanerRepository = cleanerRepository;
        this.checklistItemRepository = checklistItemRepository;
    }

    /** 退房触发：为该订单生成一条清洁任务（幂等，避免重复生成）。 */
    @Transactional
    public CleaningTask generateForCheckout(Booking booking) {
        if (booking.getId() != null && taskRepository.existsByBookingId(booking.getId())) {
            return null; // 已生成，跳过
        }
        CleaningTask task = new CleaningTask();
        task.setRoomId(booking.getRoomId());
        task.setBookingId(booking.getId());
        task.setScheduledDate(booking.getCheckOut());
        task.setStatus(CleaningStatus.PENDING);
        Long cleanerId = pickCleaner(booking.getCheckOut());
        task.setCleanerId(cleanerId);
        CleaningTask saved = taskRepository.save(task);
        createDefaultChecklist(saved.getId());
        return saved;
    }

    /**
     * 自动分配算法：选出当日负载最小的在职保洁员。
     * 无在职保洁员时返回 null（任务待人工分配）。
     */
    private Long pickCleaner(java.time.LocalDate date) {
        List<Cleaner> cleaners = cleanerRepository.findByActiveTrue();
        if (cleaners.isEmpty()) {
            return null;
        }
        return cleaners.stream()
                .min(Comparator.comparingInt(c ->
                        taskRepository.findByCleanerIdAndScheduledDate(c.getId(), date).size()))
                .map(Cleaner::getId)
                .orElse(null);
    }

    private void createDefaultChecklist(Long taskId) {
        int order = 0;
        for (String content : DEFAULT_CHECKLIST) {
            ChecklistItem item = new ChecklistItem();
            item.setTaskId(taskId);
            item.setContent(content);
            item.setChecked(false);
            item.setSortOrder(order++);
            checklistItemRepository.save(item);
        }
    }

    @Transactional(readOnly = true)
    public List<CleaningTask> findByDateRange(java.time.LocalDate from, java.time.LocalDate to) {
        return taskRepository.findByScheduledDateBetween(from, to);
    }

    @Transactional(readOnly = true)
    public CleaningTask get(Long id) {
        return taskRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("清洁任务不存在: id=" + id));
    }

    /** 拖拽调整：改派保洁员。 */
    @Transactional
    public CleaningTask reassign(Long taskId, Long cleanerId) {
        CleaningTask task = get(taskId);
        if (cleanerId != null && !cleanerRepository.existsById(cleanerId)) {
            throw new NotFoundException("保洁员不存在: id=" + cleanerId);
        }
        task.setCleanerId(cleanerId);
        return taskRepository.save(task);
    }

    @Transactional
    public CleaningTask updateStatus(Long taskId, CleaningStatus status) {
        CleaningTask task = get(taskId);
        task.setStatus(status);
        if (status == CleaningStatus.DONE) {
            task.setCompletedAt(LocalDateTime.now());
        } else {
            task.setCompletedAt(null);
        }
        return taskRepository.save(task);
    }

    @Transactional(readOnly = true)
    public List<ChecklistItem> getChecklist(Long taskId) {
        get(taskId); // 校验任务存在
        return checklistItemRepository.findByTaskIdOrderBySortOrderAsc(taskId);
    }

    /** 保洁员手机勾选检查项。 */
    @Transactional
    public ChecklistItem toggleChecklistItem(Long itemId, boolean checked) {
        ChecklistItem item = checklistItemRepository.findById(itemId)
                .orElseThrow(() -> new NotFoundException("检查项不存在: id=" + itemId));
        item.setChecked(checked);
        return checklistItemRepository.save(item);
    }
}
