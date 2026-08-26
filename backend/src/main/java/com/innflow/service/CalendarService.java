package com.innflow.service;

import com.innflow.entity.*;
import com.innflow.repository.BookingOrderRepository;
import com.innflow.repository.CleaningTaskRepository;
import com.innflow.repository.MaintenanceRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.*;

/**
 * 房态日历：把订单、封房维护、清洁任务推演为每间房每天的房态。
 * 状态优先级：维护中 > 入住中 > 已订 > 待清洁 > 空闲。
 */
@Service
public class CalendarService {

    public static final String AVAILABLE = "AVAILABLE";      // 空闲
    public static final String BOOKED = "BOOKED";            // 已订
    public static final String OCCUPIED = "OCCUPIED";        // 入住中
    public static final String TO_CLEAN = "TO_CLEAN";        // 待清洁
    public static final String MAINTENANCE = "MAINTENANCE";  // 维护中

    private final RoomService roomService;
    private final BookingOrderRepository orderRepository;
    private final MaintenanceRepository maintenanceRepository;
    private final CleaningTaskRepository taskRepository;
    private final CleaningService cleaningService;

    public CalendarService(RoomService roomService,
                           BookingOrderRepository orderRepository,
                           MaintenanceRepository maintenanceRepository,
                           CleaningTaskRepository taskRepository,
                           CleaningService cleaningService) {
        this.roomService = roomService;
        this.orderRepository = orderRepository;
        this.maintenanceRepository = maintenanceRepository;
        this.taskRepository = taskRepository;
        this.cleaningService = cleaningService;
    }

    public Map<String, Object> build(LocalDate start, LocalDate end) {
        List<Room> rooms = roomService.listRooms(false);
        Map<Long, RoomType> types = roomService.roomTypeMap();
        Map<Long, SysUser> users = cleaningService.userMap();

        List<BookingOrder> orders = orderRepository.findOccupyingInRange(start, end.plusDays(1));
        List<Maintenance> maintenances = maintenanceRepository.findAllActiveInRange(start, end);
        List<CleaningTask> tasks = taskRepository
                .findByTaskDateBetweenOrderByTaskDateAscPriorityDescIdAsc(start, end);

        // 按房间预聚合
        Map<Long, List<BookingOrder>> ordersByRoom = new HashMap<>();
        for (BookingOrder o : orders) {
            ordersByRoom.computeIfAbsent(o.getRoomId(), k -> new ArrayList<>()).add(o);
        }
        Map<Long, List<Maintenance>> mtByRoom = new HashMap<>();
        for (Maintenance m : maintenances) {
            mtByRoom.computeIfAbsent(m.getRoomId(), k -> new ArrayList<>()).add(m);
        }
        Map<String, List<CleaningTask>> tasksByRoomDate = new HashMap<>();
        for (CleaningTask t : tasks) {
            if ("CANCELLED".equals(t.getStatus())) {
                continue;
            }
            tasksByRoomDate.computeIfAbsent(cellKey(t.getRoomId(), t.getTaskDate()), k -> new ArrayList<>()).add(t);
        }

        List<Map<String, Object>> roomRows = new ArrayList<>();
        Map<String, Map<String, Object>> cells = new LinkedHashMap<>();

        List<LocalDate> dates = new ArrayList<>();
        for (LocalDate d = start; !d.isAfter(end); d = d.plusDays(1)) {
            dates.add(d);
        }

        for (Room room : rooms) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", room.getId());
            row.put("roomNo", room.getRoomNo());
            row.put("roomName", room.getName());
            RoomType type = types.get(room.getRoomTypeId());
            row.put("roomType", type == null ? "" : type.getName());
            row.put("roomTypeId", room.getRoomTypeId());
            row.put("floor", room.getFloor());
            roomRows.add(row);

            for (LocalDate d : dates) {
                Map<String, Object> cell = resolveCell(room, d,
                        ordersByRoom.getOrDefault(room.getId(), List.of()),
                        mtByRoom.getOrDefault(room.getId(), List.of()),
                        tasksByRoomDate.getOrDefault(cellKey(room.getId(), d), List.of()),
                        users);
                cells.put(room.getId() + "_" + d, cell);
            }
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("start", start);
        result.put("end", end);
        result.put("dates", dates);
        result.put("rooms", roomRows);
        result.put("cells", cells);
        return result;
    }

    private Map<String, Object> resolveCell(Room room, LocalDate date,
                                            List<BookingOrder> orders,
                                            List<Maintenance> maintenances,
                                            List<CleaningTask> tasks,
                                            Map<Long, SysUser> users) {
        Map<String, Object> cell = new LinkedHashMap<>();
        cell.put("status", AVAILABLE);
        cell.put("statusLabel", "空闲");

        // 1) 待清洁：当天有未完成清洁任务（退房当天客人离开后即可清洁）
        CleaningTask openTask = tasks.stream()
                .filter(t -> "PENDING".equals(t.getStatus()) || "ASSIGNED".equals(t.getStatus())
                        || "IN_PROGRESS".equals(t.getStatus()))
                .findFirst().orElse(null);
        if (openTask != null) {
            cell.put("status", TO_CLEAN);
            cell.put("statusLabel", "待清洁");
            cell.put("taskId", openTask.getId());
            cell.put("taskStatus", openTask.getStatus());
            SysUser a = openTask.getAssigneeId() == null ? null : users.get(openTask.getAssigneeId());
            cell.put("assigneeName", a == null ? "未分配" : a.getRealName());
        }

        // 2) 订单占用：夜区间 [checkIn, checkOut)
        for (BookingOrder o : orders) {
            boolean occupies = !date.isBefore(o.getCheckInDate()) && date.isBefore(o.getCheckOutDate());
            if (occupies) {
                if ("CHECKED_IN".equals(o.getStatus())) {
                    cell.put("status", OCCUPIED);
                    cell.put("statusLabel", "入住中");
                } else if ("CONFIRMED".equals(o.getStatus())) {
                    cell.put("status", BOOKED);
                    cell.put("statusLabel", "已订");
                }
                cell.put("orderId", o.getId());
                cell.put("orderNo", o.getOrderNo());
                cell.put("channel", o.getChannel());
                cell.put("channelName", OrderService.channelName(o.getChannel()));
                cell.put("guestName", o.getGuestName());
                cell.put("guestPhone", o.getGuestPhone());
                cell.put("checkInDate", o.getCheckInDate());
                cell.put("checkOutDate", o.getCheckOutDate());
                break;
            }
        }

        // 3) 维护中（闭区间，最高优先级）
        for (Maintenance m : maintenances) {
            if (!date.isBefore(m.getStartDate()) && !date.isAfter(m.getEndDate())) {
                cell.put("status", MAINTENANCE);
                cell.put("statusLabel", "维护中");
                cell.put("maintenanceId", m.getId());
                cell.put("maintenanceReason", m.getReason());
                break;
            }
        }
        return cell;
    }

    private String cellKey(Long roomId, LocalDate date) {
        return roomId + "_" + date;
    }
}
