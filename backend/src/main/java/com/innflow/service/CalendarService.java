package com.innflow.service;

import com.innflow.model.Booking;
import com.innflow.model.BookingStatus;
import com.innflow.model.CleaningTask;
import com.innflow.model.Room;
import com.innflow.model.TaskStatus;
import com.innflow.repository.BookingRepository;
import com.innflow.repository.CleaningTaskRepository;
import com.innflow.repository.RoomRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class CalendarService {

    private final RoomRepository roomRepository;
    private final BookingRepository bookingRepository;
    private final CleaningTaskRepository taskRepository;

    public CalendarService(RoomRepository roomRepository, BookingRepository bookingRepository,
                           CleaningTaskRepository taskRepository) {
        this.roomRepository = roomRepository;
        this.bookingRepository = bookingRepository;
        this.taskRepository = taskRepository;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> calendar(LocalDate start, LocalDate end) {
        LocalDate endExclusive = end.plusDays(1);
        List<Map<String, Object>> result = new ArrayList<>();
        for (Room room : roomRepository.findAllByOrderByNameAsc()) {
            List<Booking> bookings = bookingRepository.findCovering(
                    room.getId(),
                    List.of(BookingStatus.CHECKED_IN, BookingStatus.CONFIRMED),
                    start, endExclusive);
            Set<LocalDate> cleaningDates = new HashSet<>();
            for (CleaningTask task : taskRepository.findByRoomIdAndTaskDateBetweenAndStatusNot(
                    room.getId(), start, end, TaskStatus.DONE)) {
                cleaningDates.add(task.getTaskDate());
            }

            List<Map<String, Object>> days = new ArrayList<>();
            for (LocalDate date = start; !date.isAfter(end); date = date.plusDays(1)) {
                Map<String, Object> day = new LinkedHashMap<>();
                day.put("date", date);
                if (room.isMaintenance()) {
                    day.put("status", "MAINTENANCE");
                } else {
                    Booking checkedIn = covering(bookings, date, BookingStatus.CHECKED_IN);
                    Booking confirmed = checkedIn == null ? covering(bookings, date, BookingStatus.CONFIRMED) : null;
                    if (checkedIn != null) {
                        day.put("status", "OCCUPIED");
                        day.put("bookingId", checkedIn.getId());
                    } else if (confirmed != null) {
                        day.put("status", "BOOKED");
                        day.put("bookingId", confirmed.getId());
                    } else if (cleaningDates.contains(date)) {
                        day.put("status", "CLEANING");
                    } else {
                        day.put("status", "VACANT");
                    }
                }
                days.add(day);
            }

            Map<String, Object> roomEntry = new LinkedHashMap<>();
            roomEntry.put("roomId", room.getId());
            roomEntry.put("roomName", room.getName());
            roomEntry.put("roomType", room.getType());
            roomEntry.put("maintenance", room.isMaintenance());
            roomEntry.put("days", days);
            result.add(roomEntry);
        }
        return result;
    }

    private Booking covering(List<Booking> bookings, LocalDate date, BookingStatus status) {
        for (Booking b : bookings) {
            if (b.getStatus() == status
                    && !b.getCheckInDate().isAfter(date)
                    && b.getCheckOutDate().isAfter(date)) {
                return b;
            }
        }
        return null;
    }
}
