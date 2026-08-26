package com.innflow.service;

import com.innflow.model.Booking;
import com.innflow.model.Room;
import com.innflow.repository.BookingRepository;
import com.innflow.repository.RoomRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class StatsService {

    private final BookingRepository bookingRepository;
    private final RoomRepository roomRepository;

    public StatsService(BookingRepository bookingRepository, RoomRepository roomRepository) {
        this.bookingRepository = bookingRepository;
        this.roomRepository = roomRepository;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> summary(String month) {
        YearMonth ym = YearMonth.parse(month);
        LocalDate start = ym.atDay(1);
        LocalDate endExclusive = ym.plusMonths(1).atDay(1);
        Map<String, Object> result = compute(start, endExclusive, (int) roomRepository.count());
        result.put("month", ym.toString());
        return result;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> byChannel(LocalDate start, LocalDate end) {
        LocalDate endExclusive = end.plusDays(1);
        List<Booking> bookings = bookingRepository.findActiveInRange(start, endExclusive);
        Map<String, List<Booking>> groups = new LinkedHashMap<>();
        for (Booking b : bookings) {
            groups.computeIfAbsent(b.getChannel().name(), k -> new ArrayList<>()).add(b);
        }
        List<Map<String, Object>> result = new ArrayList<>();
        groups.forEach((channel, list) -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("channel", channel);
            m.put("orderCount", list.size());
            m.put("revenue", revenueOf(list, start, endExclusive));
            m.put("roomNights", roomNightsOf(list, start, endExclusive));
            result.add(m);
        });
        return result;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> byRoomType(LocalDate start, LocalDate end) {
        LocalDate endExclusive = end.plusDays(1);
        long days = ChronoUnit.DAYS.between(start, endExclusive);
        List<Booking> bookings = bookingRepository.findActiveInRange(start, endExclusive);
        Map<String, Long> roomCountByType = new LinkedHashMap<>();
        for (Room room : roomRepository.findAll()) {
            roomCountByType.merge(room.getType(), 1L, Long::sum);
        }
        Map<String, List<Booking>> groups = new LinkedHashMap<>();
        for (Booking b : bookings) {
            groups.computeIfAbsent(b.getRoom().getType(), k -> new ArrayList<>()).add(b);
        }
        List<Map<String, Object>> result = new ArrayList<>();
        groups.forEach((type, list) -> {
            long roomNights = roomNightsOf(list, start, endExclusive);
            long roomCount = roomCountByType.getOrDefault(type, 0L);
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("roomType", type);
            m.put("orderCount", list.size());
            m.put("revenue", revenueOf(list, start, endExclusive));
            m.put("roomNights", roomNights);
            m.put("occupancyRate", occupancyRate(roomNights, roomCount * days));
            result.add(m);
        });
        return result;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> byMonth(int year) {
        int roomCount = (int) roomRepository.count();
        List<Map<String, Object>> result = new ArrayList<>();
        for (int month = 1; month <= 12; month++) {
            YearMonth ym = YearMonth.of(year, month);
            LocalDate start = ym.atDay(1);
            LocalDate endExclusive = ym.plusMonths(1).atDay(1);
            Map<String, Object> m = compute(start, endExclusive, roomCount);
            m.put("month", ym.toString());
            result.add(m);
        }
        return result;
    }

    private Map<String, Object> compute(LocalDate start, LocalDate endExclusive, int roomCount) {
        long days = ChronoUnit.DAYS.between(start, endExclusive);
        List<Booking> bookings = bookingRepository.findActiveInRange(start, endExclusive);
        long roomNights = roomNightsOf(bookings, start, endExclusive);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("revenue", revenueOf(bookings, start, endExclusive));
        m.put("roomNightsSold", roomNights);
        m.put("occupancyRate", occupancyRate(roomNights, (long) roomCount * days));
        m.put("orderCount", bookings.size());
        return m;
    }

    /**
     * 间夜收入分摊：订单总收入按间夜数均摊，按落在区间内的间夜累加。
     */
    private BigDecimal revenueOf(List<Booking> bookings, LocalDate start, LocalDate endExclusive) {
        BigDecimal total = BigDecimal.ZERO;
        for (Booking b : bookings) {
            long nights = ChronoUnit.DAYS.between(b.getCheckInDate(), b.getCheckOutDate());
            long overlap = overlapNights(b, start, endExclusive);
            if (nights <= 0 || overlap <= 0 || b.getTotalAmount() == null) {
                continue;
            }
            BigDecimal perNight = b.getTotalAmount().divide(BigDecimal.valueOf(nights), 10, RoundingMode.HALF_UP);
            total = total.add(perNight.multiply(BigDecimal.valueOf(overlap)));
        }
        return total.setScale(2, RoundingMode.HALF_UP);
    }

    private long roomNightsOf(List<Booking> bookings, LocalDate start, LocalDate endExclusive) {
        long total = 0;
        for (Booking b : bookings) {
            total += overlapNights(b, start, endExclusive);
        }
        return total;
    }

    private long overlapNights(Booking b, LocalDate start, LocalDate endExclusive) {
        LocalDate from = b.getCheckInDate().isAfter(start) ? b.getCheckInDate() : start;
        LocalDate to = b.getCheckOutDate().isBefore(endExclusive) ? b.getCheckOutDate() : endExclusive;
        long nights = ChronoUnit.DAYS.between(from, to);
        return Math.max(0, nights);
    }

    private double occupancyRate(long roomNightsSold, long availableRoomNights) {
        if (availableRoomNights <= 0) {
            return 0;
        }
        return BigDecimal.valueOf((double) roomNightsSold / availableRoomNights)
                .setScale(4, RoundingMode.HALF_UP)
                .doubleValue();
    }
}
