package com.innflow.service;

import com.innflow.common.ApiException;
import com.innflow.common.AuthUser;
import com.innflow.common.ConflictException;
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
public class OrderService {

    public static final Set<String> CHANNELS = Set.of("MEITUAN", "CTRIP", "TUJIA", "OFFLINE", "DIRECT");
    private static final DateTimeFormatter NO_FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final BookingOrderRepository orderRepository;
    private final MaintenanceRepository maintenanceRepository;
    private final RoomService roomService;
    private final CleaningService cleaningService;
    private final GuestRepository guestRepository;
    private final RoomNightService roomNightService;

    public OrderService(BookingOrderRepository orderRepository,
                        MaintenanceRepository maintenanceRepository,
                        RoomService roomService,
                        CleaningService cleaningService,
                        GuestRepository guestRepository,
                        RoomNightService roomNightService) {
        this.orderRepository = orderRepository;
        this.maintenanceRepository = maintenanceRepository;
        this.roomService = roomService;
        this.cleaningService = cleaningService;
        this.guestRepository = guestRepository;
        this.roomNightService = roomNightService;
    }

    /**
     * 房态冲突检测（核心）：
     * 同一房间、同一日期段不得重复预订。夜区间采用半开区间 [入住日, 退房日)，
     * 重叠判定：已存在.checkIn &lt; 新.checkOut 且 已存在.checkOut &gt; 新.checkIn。
     * 同时检测封房维护期（闭区间）冲突。
     *
     * @return 冲突明细列表，空列表表示无冲突
     */
    public List<Map<String, Object>> detectConflicts(Long roomId, LocalDate checkIn, LocalDate checkOut, Long excludeOrderId) {
        List<Map<String, Object>> conflicts = new ArrayList<>();
        if (roomId == null || checkIn == null || checkOut == null) {
            return conflicts;
        }
        List<BookingOrder> orderConflicts = orderRepository.findConflicts(roomId, checkIn, checkOut, excludeOrderId);
        for (BookingOrder o : orderConflicts) {
            Map<String, Object> c = new LinkedHashMap<>();
            c.put("type", "ORDER");
            c.put("orderId", o.getId());
            c.put("orderNo", o.getOrderNo());
            c.put("channel", o.getChannel());
            c.put("guestName", o.getGuestName());
            c.put("guestPhone", o.getGuestPhone());
            c.put("checkInDate", o.getCheckInDate());
            c.put("checkOutDate", o.getCheckOutDate());
            c.put("message", "与订单 " + o.getOrderNo() + "（" + channelName(o.getChannel())
                    + "，" + o.getGuestName() + "）入住日期冲突");
            conflicts.add(c);
        }
        // 封房维护期冲突：维护期为闭区间 [start, end]，与夜区间 [checkIn, checkOut) 相交判定
        List<Maintenance> maintenances = maintenanceRepository.findActiveInRange(roomId, checkIn, checkOut.minusDays(1));
        for (Maintenance m : maintenances) {
            Map<String, Object> c = new LinkedHashMap<>();
            c.put("type", "MAINTENANCE");
            c.put("maintenanceId", m.getId());
            c.put("startDate", m.getStartDate());
            c.put("endDate", m.getEndDate());
            c.put("reason", m.getReason());
            c.put("message", "房间在 " + m.getStartDate() + " 至 " + m.getEndDate() + " 处于封房维护中："
                    + (m.getReason() == null ? "" : m.getReason()));
            conflicts.add(c);
        }
        return conflicts;
    }

    @Transactional
    public BookingOrder create(BookingOrder order, AuthUser actor) {
        validateAndFill(order);
        roomService.getRoom(order.getRoomId());
        List<Map<String, Object>> conflicts = detectConflicts(
                order.getRoomId(), order.getCheckInDate(), order.getCheckOutDate(), null);
        if (!conflicts.isEmpty()) {
            throw new ConflictException("订单保存失败：该房在所选日期内已有预订或处于维护期，存在 "
                    + conflicts.size() + " 处冲突", conflicts);
        }
        order.setOrderNo(generateOrderNo());
        if (order.getStatus() == null || order.getStatus().isBlank()) {
            order.setStatus("CONFIRMED");
        }
        order.setCreatedBy(actor == null ? null : actor.id());
        order.setCreatedAt(LocalDateTime.now());
        order.setUpdatedAt(LocalDateTime.now());
        BookingOrder saved = orderRepository.save(order);
        // 数据库层硬保证：原子写入每个房晚占用行，并发撞单时唯一键冲突 -> 409 整体回滚
        roomNightService.holdOrderNights(saved);
        // 订单确认后按退房日期自动生成清洁任务并自动派单
        cleaningService.generateForOrder(saved);
        return saved;
    }

    @Transactional
    public BookingOrder update(Long id, BookingOrder patch, AuthUser actor) {
        BookingOrder order = getOrder(id);
        if ("CANCELLED".equals(order.getStatus())) {
            throw ApiException.badRequest("已取消订单不能修改");
        }
        boolean dateOrRoomChanged = !Objects.equals(order.getRoomId(), patch.getRoomId())
                || !Objects.equals(order.getCheckInDate(), patch.getCheckInDate())
                || !Objects.equals(order.getCheckOutDate(), patch.getCheckOutDate());
        if (patch.getRoomId() != null) {
            roomService.getRoom(patch.getRoomId());
            order.setRoomId(patch.getRoomId());
        }
        if (patch.getCheckInDate() != null) {
            order.setCheckInDate(patch.getCheckInDate());
        }
        if (patch.getCheckOutDate() != null) {
            order.setCheckOutDate(patch.getCheckOutDate());
        }
        if (order.getCheckOutDate() == null || !order.getCheckOutDate().isAfter(order.getCheckInDate())) {
            throw ApiException.badRequest("退房日期必须晚于入住日期");
        }
        if (patch.getChannel() != null) {
            order.setChannel(patch.getChannel());
        }
        if (patch.getGuestName() != null) {
            order.setGuestName(patch.getGuestName());
        }
        if (patch.getGuestPhone() != null) {
            order.setGuestPhone(patch.getGuestPhone());
        }
        if (patch.getAmount() != null) {
            order.setAmount(patch.getAmount());
        }
        if (patch.getChannelOrderNo() != null) {
            order.setChannelOrderNo(patch.getChannelOrderNo());
        }
        if (patch.getRemark() != null) {
            order.setRemark(patch.getRemark());
        }
        List<Map<String, Object>> conflicts = detectConflicts(
                order.getRoomId(), order.getCheckInDate(), order.getCheckOutDate(), order.getId());
        if (!conflicts.isEmpty()) {
            throw new ConflictException("订单修改失败：新的日期/房间存在 "
                    + conflicts.size() + " 处冲突", conflicts);
        }
        order.setUpdatedAt(LocalDateTime.now());
        BookingOrder saved = orderRepository.save(order);
        if (dateOrRoomChanged) {
            // 重建房晚占用：先释放旧夜，再原子占用新夜（并发冲突 -> 409，随事务整体回滚）
            roomNightService.releaseOrderNights(saved.getId());
            roomNightService.holdOrderNights(saved);
            // 日期/房间变更：原未开始的清洁任务作废，按新退房日重新生成并派单
            cleaningService.cancelTasksForOrder(saved.getId());
            cleaningService.generateForOrder(saved);
        }
        return saved;
    }

    /** 办理入住 */
    @Transactional
    public BookingOrder checkIn(Long id) {
        BookingOrder order = getOrder(id);
        if (!"CONFIRMED".equals(order.getStatus())) {
            throw ApiException.badRequest("只有已确认订单可以办理入住");
        }
        order.setStatus("CHECKED_IN");
        order.setUpdatedAt(LocalDateTime.now());
        BookingOrder saved = orderRepository.save(order);
        for (Guest g : guestRepository.findByOrderIdOrderByIdAsc(id)) {
            if (g.getCheckInTime() == null) {
                g.setCheckInTime(LocalDateTime.now());
                guestRepository.save(g);
            }
        }
        return saved;
    }

    /** 办理退房：触发当日清洁任务（若未生成则补生成） */
    @Transactional
    public BookingOrder checkOut(Long id) {
        BookingOrder order = getOrder(id);
        if (!"CHECKED_IN".equals(order.getStatus())) {
            throw ApiException.badRequest("只有入住中的订单可以办理退房");
        }
        order.setStatus("CHECKED_OUT");
        order.setUpdatedAt(LocalDateTime.now());
        BookingOrder saved = orderRepository.save(order);
        for (Guest g : guestRepository.findByOrderIdOrderByIdAsc(id)) {
            g.setCheckOutTime(LocalDateTime.now());
            guestRepository.save(g);
        }
        cleaningService.generateForOrder(saved);
        return saved;
    }

    @Transactional
    public BookingOrder cancel(Long id) {
        BookingOrder order = getOrder(id);
        if ("CHECKED_OUT".equals(order.getStatus())) {
            throw ApiException.badRequest("已退房订单不能取消");
        }
        if ("CANCELLED".equals(order.getStatus())) {
            return order;
        }
        order.setStatus("CANCELLED");
        order.setUpdatedAt(LocalDateTime.now());
        BookingOrder saved = orderRepository.save(order);
        // 取消后释放房晚占用，同房同夜立即可以重新预订
        roomNightService.releaseOrderNights(saved.getId());
        cleaningService.cancelTasksForOrder(saved.getId());
        return saved;
    }

    public BookingOrder getOrder(Long id) {
        return orderRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("订单不存在: " + id));
    }

    /** 列表查询，可按渠道/状态/房间/关键字过滤，并附带房间与房型信息 */
    public List<Map<String, Object>> list(String channel, String status, Long roomId, String keyword) {
        List<BookingOrder> orders = orderRepository.findAllByOrderByCreatedAtDesc();
        Map<Long, Room> rooms = roomService.roomMap();
        Map<Long, RoomType> types = roomService.roomTypeMap();
        List<Map<String, Object>> result = new ArrayList<>();
        for (BookingOrder o : orders) {
            if (channel != null && !channel.isBlank() && !channel.equals(o.getChannel())) {
                continue;
            }
            if (status != null && !status.isBlank() && !status.equals(o.getStatus())) {
                continue;
            }
            if (roomId != null && !roomId.equals(o.getRoomId())) {
                continue;
            }
            if (keyword != null && !keyword.isBlank()) {
                String kw = keyword.toLowerCase();
                String hay = (str(o.getGuestName()) + str(o.getGuestPhone()) + str(o.getOrderNo())
                        + str(o.getChannelOrderNo())).toLowerCase();
                if (!hay.contains(kw)) {
                    continue;
                }
            }
            result.add(enrich(o, rooms, types));
        }
        return result;
    }

    public Map<String, Object> enrich(BookingOrder o, Map<Long, Room> rooms, Map<Long, RoomType> types) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", o.getId());
        m.put("orderNo", o.getOrderNo());
        m.put("channel", o.getChannel());
        m.put("channelName", channelName(o.getChannel()));
        m.put("channelOrderNo", o.getChannelOrderNo());
        m.put("roomId", o.getRoomId());
        m.put("guestName", o.getGuestName());
        m.put("guestPhone", o.getGuestPhone());
        m.put("checkInDate", o.getCheckInDate());
        m.put("checkOutDate", o.getCheckOutDate());
        m.put("nights", java.time.temporal.ChronoUnit.DAYS.between(o.getCheckInDate(), o.getCheckOutDate()));
        m.put("status", o.getStatus());
        m.put("amount", o.getAmount());
        m.put("remark", o.getRemark());
        m.put("createdAt", o.getCreatedAt());
        Room room = rooms.get(o.getRoomId());
        if (room != null) {
            m.put("roomNo", room.getRoomNo());
            m.put("roomName", room.getName());
            RoomType type = types.get(room.getRoomTypeId());
            m.put("roomType", type == null ? "" : type.getName());
        }
        return m;
    }

    private void validateAndFill(BookingOrder order) {
        if (order.getChannel() == null || !CHANNELS.contains(order.getChannel())) {
            throw ApiException.badRequest("订单渠道无效，支持：美团/携程/途家/线下/直客");
        }
        if (order.getRoomId() == null) {
            throw ApiException.badRequest("请选择预订房间");
        }
        if (order.getCheckInDate() == null || order.getCheckOutDate() == null) {
            throw ApiException.badRequest("请选择入住和退房日期");
        }
        if (!order.getCheckOutDate().isAfter(order.getCheckInDate())) {
            throw ApiException.badRequest("退房日期必须晚于入住日期");
        }
        if (order.getCheckInDate().isBefore(LocalDate.now().minusYears(1))) {
            throw ApiException.badRequest("入住日期过早");
        }
    }

    private String generateOrderNo() {
        return "OD" + LocalDateTime.now().format(NO_FMT)
                + String.format("%03d", ThreadLocalRandom.current().nextInt(1000));
    }

    private String str(String s) {
        return s == null ? "" : s;
    }

    public static String channelName(String channel) {
        return switch (channel) {
            case "MEITUAN" -> "美团";
            case "CTRIP" -> "携程";
            case "TUJIA" -> "途家";
            case "OFFLINE" -> "线下";
            case "DIRECT" -> "直客";
            default -> channel;
        };
    }
}
