package com.innflow.service;

import com.innflow.common.Enums;
import com.innflow.dto.RevenueStats;
import com.innflow.entity.Booking;
import com.innflow.entity.Room;
import com.innflow.entity.RoomType;
import com.innflow.repository.BookingRepository;
import com.innflow.repository.RoomRepository;
import com.innflow.repository.RoomTypeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class RevenueService {

    private final BookingRepository bookingRepository;
    private final RoomRepository roomRepository;
    private final RoomTypeRepository roomTypeRepository;

    @Transactional(readOnly = true)
    public RevenueStats getStats(LocalDate start, LocalDate end) {
        List<Booking> bookings = bookingRepository.findInDateRange(start, end);
        List<Booking> activeBookings = bookings.stream()
                .filter(b -> b.getStatus() != Enums.BookingStatus.CANCELLED)
                .toList();

        Map<Long, String> typeNameMap = roomTypeRepository.findAll().stream()
                .collect(Collectors.toMap(RoomType::getId, RoomType::getName));
        Map<Long, Long> roomTypeOfRoom = roomRepository.findAll().stream()
                .collect(Collectors.toMap(Room::getId, Room::getRoomTypeId));

        RevenueStats stats = new RevenueStats();
        stats.setStartDate(start.toString());
        stats.setEndDate(end.toString());

        BigDecimal totalRevenue = activeBookings.stream()
                .map(Booking::getTotalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        stats.setTotalRevenue(totalRevenue);
        stats.setTotalBookings(activeBookings.size());

        int totalRoomNights = activeBookings.stream()
                .mapToInt(b -> (int) ChronoUnit.DAYS.between(b.getCheckInDate(), b.getCheckOutDate()))
                .sum();
        stats.setTotalRoomNights(totalRoomNights);

        long totalRooms = roomRepository.count();
        long daysInRange = ChronoUnit.DAYS.between(start, end) + 1;
        long availableRoomNights = totalRooms * daysInRange;
        double occupancy = availableRoomNights == 0 ? 0 :
                (totalRoomNights * 100.0 / availableRoomNights);
        stats.setOccupancyRate(Math.round(occupancy * 10.0) / 10.0);

        Map<Enums.Channel, List<Booking>> byChannel = activeBookings.stream()
                .collect(Collectors.groupingBy(Booking::getChannel));
        List<RevenueStats.ChannelRevenue> channelRevenues = new ArrayList<>();
        for (Enums.Channel ch : Enums.Channel.values()) {
            List<Booking> list = byChannel.getOrDefault(ch, List.of());
            RevenueStats.ChannelRevenue cr = new RevenueStats.ChannelRevenue();
            cr.setChannel(ch.name());
            cr.setRevenue(list.stream().map(Booking::getTotalAmount).reduce(BigDecimal.ZERO, BigDecimal::add));
            cr.setBookings(list.size());
            channelRevenues.add(cr);
        }
        stats.setByChannel(channelRevenues);

        Map<Long, List<Booking>> byType = new HashMap<>();
        for (Booking b : activeBookings) {
            Long typeId = roomTypeOfRoom.get(b.getRoomId());
            if (typeId != null) {
                byType.computeIfAbsent(typeId, k -> new ArrayList<>()).add(b);
            }
        }
        List<RevenueStats.RoomTypeRevenue> typeRevenues = new ArrayList<>();
        for (Map.Entry<Long, List<Booking>> entry : byType.entrySet()) {
            RevenueStats.RoomTypeRevenue rt = new RevenueStats.RoomTypeRevenue();
            rt.setRoomTypeId(entry.getKey());
            rt.setRoomTypeName(typeNameMap.get(entry.getKey()));
            rt.setRevenue(entry.getValue().stream().map(Booking::getTotalAmount).reduce(BigDecimal.ZERO, BigDecimal::add));
            rt.setBookings(entry.getValue().size());
            rt.setRoomNights(entry.getValue().stream()
                    .mapToInt(b -> (int) ChronoUnit.DAYS.between(b.getCheckInDate(), b.getCheckOutDate()))
                    .sum());
            typeRevenues.add(rt);
        }
        stats.setByRoomType(typeRevenues);

        Map<String, List<Booking>> byMonth = activeBookings.stream()
                .collect(Collectors.groupingBy(b -> b.getCheckInDate().format(DateTimeFormatter.ofPattern("yyyy-MM"))));
        List<RevenueStats.MonthlyRevenue> monthly = new ArrayList<>();
        for (Map.Entry<String, List<Booking>> entry : byMonth.entrySet()) {
            RevenueStats.MonthlyRevenue mr = new RevenueStats.MonthlyRevenue();
            mr.setMonth(entry.getKey());
            mr.setRevenue(entry.getValue().stream().map(Booking::getTotalAmount).reduce(BigDecimal.ZERO, BigDecimal::add));
            mr.setBookings(entry.getValue().size());
            monthly.add(mr);
        }
        monthly.sort(Comparator.comparing(RevenueStats.MonthlyRevenue::getMonth));
        stats.setByMonth(monthly);

        return stats;
    }
}
