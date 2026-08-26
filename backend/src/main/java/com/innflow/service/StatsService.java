package com.innflow.service;

import com.innflow.entity.BookingOrder;
import com.innflow.entity.CleaningTask;
import com.innflow.entity.Room;
import com.innflow.entity.RoomType;
import com.innflow.repository.BookingOrderRepository;
import com.innflow.repository.CleaningTaskRepository;
import com.innflow.repository.SysUserRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
public class StatsService {

    private final BookingOrderRepository orderRepository;
    private final CleaningTaskRepository taskRepository;
    private final ExceptionService exceptionService;
    private final RoomService roomService;
    private final SysUserRepository userRepository;

    public StatsService(BookingOrderRepository orderRepository,
                        CleaningTaskRepository taskRepository,
                        ExceptionService exceptionService,
                        RoomService roomService,
                        SysUserRepository userRepository) {
        this.orderRepository = orderRepository;
        this.taskRepository = taskRepository;
        this.exceptionService = exceptionService;
        this.roomService = roomService;
        this.userRepository = userRepository;
    }

    /** 今日概览看板 */
    public Map<String, Object> overview() {
        LocalDate today = LocalDate.now();
        List<Room> rooms = roomService.listRooms(false);
        long totalRooms = rooms.size();

        List<BookingOrder> all = orderRepository.findAll();
        long occupied = all.stream().filter(o -> "CHECKED_IN".equals(o.getStatus())
                && !today.isBefore(o.getCheckInDate()) && today.isBefore(o.getCheckOutDate())).count();
        long arrivals = all.stream().filter(o -> "CONFIRMED".equals(o.getStatus())
                && today.equals(o.getCheckInDate())).count();
        long departures = all.stream().filter(o -> "CHECKED_IN".equals(o.getStatus())
                && today.equals(o.getCheckOutDate())).count();

        List<CleaningTask> openTasks = taskRepository.findOpenTasksUntil(today);
        long cleanerCount = userRepository.findByRoleAndActiveTrueOrderByIdAsc("CLEANER").size();

        YearMonth month = YearMonth.from(today);
        BigDecimal monthRevenue = BigDecimal.ZERO;
        for (BookingOrder o : orderRepository.findForStats(month.atDay(1), month.plusMonths(1).atDay(1))) {
            if (o.getAmount() != null) {
                monthRevenue = monthRevenue.add(o.getAmount());
            }
        }

        Map<String, Object> m = new LinkedHashMap<>();
        m.put("date", today);
        m.put("totalRooms", totalRooms);
        m.put("occupiedRooms", occupied);
        m.put("occupancyRate", totalRooms == 0 ? 0 : Math.round(occupied * 1000.0 / totalRooms) / 10.0);
        m.put("arrivalsToday", arrivals);
        m.put("departuresToday", departures);
        m.put("openCleaningTasks", openTasks.size());
        m.put("cleanerCount", cleanerCount);
        m.put("openExceptions", exceptionService.openCount());
        m.put("monthRevenue", monthRevenue);
        return m;
    }

    /**
     * 收入统计：按渠道、按房型、按日聚合，并计算区间入住率。
     * 入住率 = 区间内实际售出房晚数 /（营业房间数 × 区间天数）。
     */
    public Map<String, Object> revenue(LocalDate from, LocalDate to) {
        if (from == null) {
            from = LocalDate.now().withDayOfMonth(1);
        }
        if (to == null) {
            to = LocalDate.now();
        }
        // 查询与 [from, to] 夜区间相交的全部未取消订单（含已退房）
        List<BookingOrder> orders = orderRepository.findRevenueInRange(from, to.plusDays(1));

        Map<Long, Room> rooms = roomService.roomMap();
        Map<Long, RoomType> types = roomService.roomTypeMap();

        Map<String, BigDecimal> amountByChannel = new LinkedHashMap<>();
        Map<String, Long> countByChannel = new LinkedHashMap<>();
        Map<String, BigDecimal> amountByType = new LinkedHashMap<>();
        Map<String, Long> nightsByType = new LinkedHashMap<>();

        BigDecimal totalAmount = BigDecimal.ZERO;
        long totalOrderCount = 0;
        long soldNights = 0;

        // 每日售出房晚（入住率曲线）
        Map<LocalDate, Long> nightlyOccupied = new TreeMap<>();
        Map<LocalDate, BigDecimal> dailyAmount = new TreeMap<>();
        for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
            nightlyOccupied.put(d, 0L);
            dailyAmount.put(d, BigDecimal.ZERO);
        }

        for (BookingOrder o : orders) {
            long nights = nightsInRange(o, from, to);
            soldNights += nights;
            // 收入按入住日落入区间的订单全额确认
            boolean checkInInRange = !o.getCheckInDate().isBefore(from) && !o.getCheckInDate().isAfter(to);
            BigDecimal amount = o.getAmount() == null ? BigDecimal.ZERO : o.getAmount();
            if (checkInInRange) {
                totalAmount = totalAmount.add(amount);
                totalOrderCount++;
                amountByChannel.merge(o.getChannel(), amount, BigDecimal::add);
                countByChannel.merge(o.getChannel(), 1L, Long::sum);
                dailyAmount.merge(o.getCheckInDate(), amount, BigDecimal::add);

                Room room = rooms.get(o.getRoomId());
                String typeName = room == null ? "未知房型"
                        : Optional.ofNullable(types.get(room.getRoomTypeId())).map(RoomType::getName).orElse("未知房型");
                amountByType.merge(typeName, amount, BigDecimal::add);
            }
            Room room = rooms.get(o.getRoomId());
            String typeName = room == null ? "未知房型"
                    : Optional.ofNullable(types.get(room.getRoomTypeId())).map(RoomType::getName).orElse("未知房型");
            nightsByType.merge(typeName, nights, Long::sum);

            for (LocalDate d = max(o.getCheckInDate(), from); d.isBefore(min(o.getCheckOutDate(), to.plusDays(1))); d = d.plusDays(1)) {
                nightlyOccupied.merge(d, 1L, Long::sum);
            }
        }

        long days = ChronoUnit.DAYS.between(from, to) + 1;
        long roomCount = roomService.listRooms(false).size();
        double occupancyRate = roomCount == 0 ? 0 : Math.round(soldNights * 1000.0 / (roomCount * days)) / 10.0;

        List<Map<String, Object>> byChannel = new ArrayList<>();
        for (String ch : List.of("MEITUAN", "CTRIP", "TUJIA", "OFFLINE", "DIRECT")) {
            if (amountByChannel.containsKey(ch)) {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("channel", ch);
                row.put("channelName", OrderService.channelName(ch));
                row.put("amount", amountByChannel.get(ch));
                row.put("orderCount", countByChannel.getOrDefault(ch, 0L));
                byChannel.add(row);
            }
        }
        List<Map<String, Object>> byRoomType = new ArrayList<>();
        for (Map.Entry<String, BigDecimal> e : amountByType.entrySet()) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("roomType", e.getKey());
            row.put("amount", e.getValue());
            row.put("nights", nightsByType.getOrDefault(e.getKey(), 0L));
            byRoomType.add(row);
        }
        List<Map<String, Object>> daily = new ArrayList<>();
        for (LocalDate d : nightlyOccupied.keySet()) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("date", d);
            row.put("occupiedRooms", nightlyOccupied.get(d));
            row.put("amount", dailyAmount.get(d));
            daily.add(row);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("from", from);
        result.put("to", to);
        result.put("totalAmount", totalAmount);
        result.put("orderCount", totalOrderCount);
        result.put("soldNights", soldNights);
        result.put("occupancyRate", occupancyRate);
        result.put("byChannel", byChannel);
        result.put("byRoomType", byRoomType);
        result.put("daily", daily);
        return result;
    }

    private long nightsInRange(BookingOrder o, LocalDate from, LocalDate to) {
        LocalDate s = max(o.getCheckInDate(), from);
        LocalDate e = min(o.getCheckOutDate(), to.plusDays(1));
        long n = ChronoUnit.DAYS.between(s, e);
        return Math.max(n, 0);
    }

    private LocalDate max(LocalDate a, LocalDate b) {
        return a.isAfter(b) ? a : b;
    }

    private LocalDate min(LocalDate a, LocalDate b) {
        return a.isBefore(b) ? a : b;
    }
}
