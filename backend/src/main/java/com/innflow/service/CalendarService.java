package com.innflow.service;

import com.innflow.domain.*;
import com.innflow.dto.CalendarCell;
import com.innflow.dto.CalendarRow;
import com.innflow.repository.BookingRepository;
import com.innflow.repository.CleaningTaskRepository;
import com.innflow.repository.RoomRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;

/**
 * 房态日历服务。综合订单与清洁任务，计算每间房每天的房态：
 * 维护中 > 待清洁 > 入住中 > 已订 > 空闲（优先级从高到低）。
 */
@Service
public class CalendarService {

    private final RoomRepository roomRepository;
    private final BookingRepository bookingRepository;
    private final CleaningTaskRepository cleaningTaskRepository;

    public CalendarService(RoomRepository roomRepository,
                           BookingRepository bookingRepository,
                           CleaningTaskRepository cleaningTaskRepository) {
        this.roomRepository = roomRepository;
        this.bookingRepository = bookingRepository;
        this.cleaningTaskRepository = cleaningTaskRepository;
    }

    @Transactional(readOnly = true)
    public List<CalendarRow> buildCalendar(LocalDate from, LocalDate to) {
        if (from == null || to == null || to.isBefore(from)) {
            throw new IllegalArgumentException("日期范围不合法");
        }
        List<Room> rooms = roomRepository.findAll();
        // 日历渲染需覆盖 [from, to] 每一天，故订单查询窗口右端为 to+1
        List<Booking> bookings = bookingRepository.findActiveInRange(from, to.plusDays(1));
        List<CleaningTask> cleanings = cleaningTaskRepository.findByScheduledDateBetween(from, to);

        Map<Long, List<Booking>> bookingsByRoom = new HashMap<>();
        for (Booking b : bookings) {
            bookingsByRoom.computeIfAbsent(b.getRoomId(), k -> new ArrayList<>()).add(b);
        }
        Map<Long, List<CleaningTask>> cleaningByRoom = new HashMap<>();
        for (CleaningTask t : cleanings) {
            cleaningByRoom.computeIfAbsent(t.getRoomId(), k -> new ArrayList<>()).add(t);
        }

        List<CalendarRow> rows = new ArrayList<>();
        for (Room room : rooms) {
            CalendarRow row = new CalendarRow();
            row.setRoomId(room.getId());
            row.setRoomName(room.getName());
            row.setRoomType(room.getRoomType());
            row.setCells(buildCells(room,
                    bookingsByRoom.getOrDefault(room.getId(), List.of()),
                    cleaningByRoom.getOrDefault(room.getId(), List.of()),
                    from, to));
            rows.add(row);
        }
        return rows;
    }

    private List<CalendarCell> buildCells(Room room, List<Booking> bookings,
                                          List<CleaningTask> cleanings,
                                          LocalDate from, LocalDate to) {
        List<CalendarCell> cells = new ArrayList<>();
        for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
            CalendarCell cell = new CalendarCell();
            cell.setDate(d);

            // 匹配当天订单：[checkIn, checkOut) 含 d
            Booking hit = null;
            for (Booking b : bookings) {
                if (!d.isBefore(b.getCheckIn()) && d.isBefore(b.getCheckOut())) {
                    hit = b;
                    break;
                }
            }
            boolean toClean = hasPendingCleaning(cleanings, d);

            RoomDayStatus status;
            if (room.isMaintenance()) {
                status = RoomDayStatus.MAINTENANCE;
            } else if (toClean && hit == null) {
                status = RoomDayStatus.TO_CLEAN;
            } else if (hit != null) {
                status = (hit.getStatus() == BookingStatus.CHECKED_IN)
                        ? RoomDayStatus.CHECKED_IN : RoomDayStatus.BOOKED;
                cell.setBookingId(hit.getId());
                cell.setGuestName(hit.getGuestName());
                cell.setChannelLabel(hit.getChannel().getLabel());
            } else {
                status = RoomDayStatus.FREE;
            }
            cell.setStatus(status);
            cells.add(cell);
        }
        return cells;
    }

    private boolean hasPendingCleaning(List<CleaningTask> cleanings, LocalDate d) {
        for (CleaningTask t : cleanings) {
            if (t.getScheduledDate().equals(d) && t.getStatus() != CleaningStatus.DONE) {
                return true;
            }
        }
        return false;
    }
}
