package com.innflow.service;

import com.innflow.domain.Booking;
import com.innflow.domain.BookingStatus;
import com.innflow.domain.Room;
import com.innflow.dto.RevenueStat;
import com.innflow.repository.BookingRepository;
import com.innflow.repository.RoomRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 收入统计服务：按渠道 / 房型 / 月份聚合入住率与收入。
 * 仅统计未取消订单；间夜数按订单落在统计窗口内的天数计。
 */
@Service
public class RevenueService {

    private final BookingRepository bookingRepository;
    private final RoomRepository roomRepository;

    public RevenueService(BookingRepository bookingRepository, RoomRepository roomRepository) {
        this.bookingRepository = bookingRepository;
        this.roomRepository = roomRepository;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> summary(LocalDate from, LocalDate to) {
        if (from == null || to == null || to.isBefore(from)) {
            throw new IllegalArgumentException("日期范围不合法");
        }
        List<Booking> bookings = bookingRepository.findActiveInRange(from, to.plusDays(1));
        Map<Long, Room> roomMap = roomRepository.findAll().stream()
                .collect(Collectors.toMap(Room::getId, r -> r));

        Map<String, long[]> byChannel = new LinkedHashMap<>();   // [orderCount, roomNights]
        Map<String, BigDecimal> revChannel = new LinkedHashMap<>();
        Map<String, long[]> byType = new LinkedHashMap<>();
        Map<String, BigDecimal> revType = new LinkedHashMap<>();
        Map<String, long[]> byMonth = new TreeMap<>();
        Map<String, BigDecimal> revMonth = new TreeMap<>();

        long totalNights = 0;
        BigDecimal totalRevenue = BigDecimal.ZERO;

        for (Booking b : bookings) {
            long nights = overlapNights(b, from, to);
            if (nights <= 0) continue;
            BigDecimal revenue = allocateRevenue(b, nights);

            String channelKey = b.getChannel().getLabel();
            accumulate(byChannel, revChannel, channelKey, nights, revenue);

            Room room = roomMap.get(b.getRoomId());
            String typeKey = room != null ? room.getRoomType() : "未知房型";
            accumulate(byType, revType, typeKey, nights, revenue);

            String monthKey = b.getCheckIn().getYear() + "-"
                    + String.format("%02d", b.getCheckIn().getMonthValue());
            accumulate(byMonth, revMonth, monthKey, nights, revenue);

            totalNights += nights;
            totalRevenue = totalRevenue.add(revenue);
        }

        long windowDays = ChronoUnit.DAYS.between(from, to) + 1;
        long capacity = windowDays * roomMap.size();
        double occupancy = capacity > 0 ? (double) totalNights / capacity : 0.0;

        Map<String, Object> result = new HashMap<>();
        result.put("byChannel", toStatList(byChannel, revChannel));
        result.put("byRoomType", toStatList(byType, revType));
        result.put("byMonth", toStatList(byMonth, revMonth));
        result.put("totalRoomNights", totalNights);
        result.put("totalRevenue", totalRevenue);
        result.put("occupancyRate", Math.round(occupancy * 10000) / 100.0); // 百分比，保留两位
        return result;
    }

    private void accumulate(Map<String, long[]> counters, Map<String, BigDecimal> revenues,
                            String key, long nights, BigDecimal revenue) {
        long[] c = counters.computeIfAbsent(key, k -> new long[2]);
        c[0] += 1;
        c[1] += nights;
        revenues.merge(key, revenue, BigDecimal::add);
    }

    private List<RevenueStat> toStatList(Map<String, long[]> counters, Map<String, BigDecimal> revenues) {
        List<RevenueStat> list = new ArrayList<>();
        for (Map.Entry<String, long[]> e : counters.entrySet()) {
            list.add(new RevenueStat(e.getKey(), e.getValue()[0], e.getValue()[1],
                    revenues.getOrDefault(e.getKey(), BigDecimal.ZERO)));
        }
        return list;
    }

    /** 订单 [checkIn, checkOut) 与统计窗口 [from, to] 的重叠间夜数。 */
    private long overlapNights(Booking b, LocalDate from, LocalDate to) {
        LocalDate start = b.getCheckIn().isAfter(from) ? b.getCheckIn() : from;
        LocalDate endExclusive = b.getCheckOut().isBefore(to.plusDays(1)) ? b.getCheckOut() : to.plusDays(1);
        long nights = ChronoUnit.DAYS.between(start, endExclusive);
        return Math.max(nights, 0);
    }

    /** 按重叠间夜占订单总间夜的比例分摊订单金额，避免窗口边界重复计收。 */
    private BigDecimal allocateRevenue(Booking b, long overlapNights) {
        long totalNights = ChronoUnit.DAYS.between(b.getCheckIn(), b.getCheckOut());
        if (totalNights <= 0) return BigDecimal.ZERO;
        if (overlapNights >= totalNights) return b.getAmount();
        return b.getAmount()
                .multiply(BigDecimal.valueOf(overlapNights))
                .divide(BigDecimal.valueOf(totalNights), 2, BigDecimal.ROUND_HALF_UP);
    }
}
