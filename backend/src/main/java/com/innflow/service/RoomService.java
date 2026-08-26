package com.innflow.service;

import com.innflow.common.Enums;
import com.innflow.dto.RoomCalendarResponse;
import com.innflow.entity.*;
import com.innflow.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class RoomService {

    private final RoomRepository roomRepository;
    private final RoomTypeRepository roomTypeRepository;
    private final BookingRepository bookingRepository;
    private final CleaningTaskRepository cleaningTaskRepository;
    private final RoomMaintenanceRepository maintenanceRepository;
    private final CleanerRepository cleanerRepository;

    @Transactional(readOnly = true)
    public List<Room> findAll() {
        return roomRepository.findAll();
    }

    @Transactional(readOnly = true)
    public List<Room> findActive() {
        return roomRepository.findByActiveTrue();
    }

    @Transactional(readOnly = true)
    public Room findById(Long id) {
        return roomRepository.findById(id)
                .orElseThrow(() -> new com.innflow.common.BusinessException("房间不存在: " + id));
    }

    @Transactional
    public Room save(Room room) {
        if (room.getId() == null && roomRepository.existsByRoomNumber(room.getRoomNumber())) {
            throw new com.innflow.common.BusinessException("房号已存在: " + room.getRoomNumber());
        }
        return roomRepository.save(room);
    }

    @Transactional
    public void delete(Long id) {
        roomRepository.deleteById(id);
    }

    @Transactional(readOnly = true)
    public List<RoomCalendarResponse> getCalendar(LocalDate start, LocalDate end) {
        List<Room> rooms = roomRepository.findByActiveTrue();
        if (rooms.isEmpty()) {
            return List.of();
        }

        List<Long> roomIds = rooms.stream().map(Room::getId).toList();
        Map<Long, String> typeNameMap = roomTypeRepository.findAll().stream()
                .collect(Collectors.toMap(RoomType::getId, RoomType::getName));

        List<Booking> bookings = bookingRepository.findByRoomIdsAndDateRange(roomIds, start, end);
        List<CleaningTask> tasks = cleaningTaskRepository.findByScheduledDateBetween(start, end);
        List<RoomMaintenance> maintenances = maintenanceRepository.findAll().stream()
                .filter(m -> !m.getEndDate().isBefore(start) && !m.getStartDate().isAfter(end))
                .toList();

        Map<Long, Cleaner> cleanerMap = cleanerRepository.findAll().stream()
                .collect(Collectors.toMap(Cleaner::getId, c -> c));

        Map<Long, List<Booking>> bookingsByRoom = bookings.stream()
                .collect(Collectors.groupingBy(Booking::getRoomId));
        Map<Long, List<CleaningTask>> tasksByRoom = tasks.stream()
                .collect(Collectors.groupingBy(CleaningTask::getRoomId));
        Map<Long, List<RoomMaintenance>> maintByRoom = maintenances.stream()
                .collect(Collectors.groupingBy(RoomMaintenance::getRoomId));

        List<RoomCalendarResponse> result = new ArrayList<>();
        for (Room room : rooms) {
            RoomCalendarResponse rcr = new RoomCalendarResponse();
            rcr.setRoomId(room.getId());
            rcr.setRoomNumber(room.getRoomNumber());
            rcr.setRoomName(room.getName());
            rcr.setRoomTypeId(room.getRoomTypeId());
            rcr.setRoomTypeName(typeNameMap.get(room.getRoomTypeId()));
            rcr.setFloor(room.getFloor());

            List<Booking> roomBookings = bookingsByRoom.getOrDefault(room.getId(), List.of());
            List<CleaningTask> roomTasks = tasksByRoom.getOrDefault(room.getId(), List.of());
            List<RoomMaintenance> roomMaint = maintByRoom.getOrDefault(room.getId(), List.of());

            List<RoomCalendarResponse.DayStatus> days = new ArrayList<>();
            LocalDate cursor = start;
            while (!cursor.isAfter(end)) {
                days.add(buildDayStatus(cursor, roomBookings, roomTasks, roomMaint, cleanerMap));
                cursor = cursor.plusDays(1);
            }
            rcr.setDays(days);
            result.add(rcr);
        }
        return result;
    }

    private RoomCalendarResponse.DayStatus buildDayStatus(LocalDate date,
                                                          List<Booking> bookings,
                                                          List<CleaningTask> tasks,
                                                          List<RoomMaintenance> maintenances,
                                                          Map<Long, Cleaner> cleanerMap) {
        RoomCalendarResponse.DayStatus day = new RoomCalendarResponse.DayStatus();
        day.setDate(date.toString());
        day.setStatus(Enums.RoomStatus.AVAILABLE.name());

        for (RoomMaintenance m : maintenances) {
            if (!date.isBefore(m.getStartDate()) && !date.isAfter(m.getEndDate())) {
                day.setStatus(Enums.RoomStatus.MAINTENANCE.name());
                day.setMaintenance(true);
                break;
            }
        }

        Booking activeBooking = null;
        for (Booking b : bookings) {
            if (b.getStatus() == Enums.BookingStatus.CANCELLED) {
                continue;
            }
            boolean occupies = !date.isBefore(b.getCheckInDate()) && date.isBefore(b.getCheckOutDate());
            if (occupies) {
                activeBooking = b;
                break;
            }
        }

        if (activeBooking != null) {
            day.setBookingId(activeBooking.getId());
            day.setOrderNo(activeBooking.getOrderNo());
            day.setChannel(activeBooking.getChannel() != null ? activeBooking.getChannel().name() : null);
            day.setGuestName(activeBooking.getGuestName());
            if (activeBooking.getStatus() == Enums.BookingStatus.CHECKED_IN) {
                day.setStatus(Enums.RoomStatus.OCCUPIED.name());
            } else {
                day.setStatus(Enums.RoomStatus.BOOKED.name());
            }
        }

        CleaningTask checkoutTask = null;
        for (CleaningTask t : tasks) {
            if (date.equals(t.getScheduledDate())) {
                checkoutTask = t;
                break;
            }
        }

        if (checkoutTask != null) {
            day.setCleaningTaskId(checkoutTask.getId());
            day.setCleaningStatus(checkoutTask.getStatus() != null ? checkoutTask.getStatus().name() : null);
            if (checkoutTask.getCleanerId() != null) {
                day.setCleanerId(checkoutTask.getCleanerId());
                Cleaner c = cleanerMap.get(checkoutTask.getCleanerId());
                day.setCleanerName(c != null ? c.getName() : null);
            }
            if (checkoutTask.getStatus() != Enums.CleaningTaskStatus.COMPLETED
                    && day.getStatus().equals(Enums.RoomStatus.AVAILABLE.name())) {
                day.setStatus(Enums.RoomStatus.PENDING_CLEANING.name());
            }
        }

        return day;
    }
}
