package com.innflow.service;

import com.innflow.common.BusinessException;
import com.innflow.common.Enums;
import com.innflow.dto.BookingRequest;
import com.innflow.dto.ConflictResponse;
import com.innflow.entity.Booking;
import com.innflow.entity.BookingNight;
import com.innflow.entity.Room;
import com.innflow.entity.RoomMaintenance;
import com.innflow.repository.BookingNightRepository;
import com.innflow.repository.BookingRepository;
import com.innflow.repository.RoomMaintenanceRepository;
import com.innflow.repository.RoomRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class BookingService {

    private static final List<Enums.BookingStatus> ACTIVE_STATUSES = Arrays.asList(
            Enums.BookingStatus.CONFIRMED,
            Enums.BookingStatus.CHECKED_IN
    );

    private final BookingRepository bookingRepository;
    private final BookingNightRepository bookingNightRepository;
    private final RoomRepository roomRepository;
    private final RoomMaintenanceRepository maintenanceRepository;
    private final CleaningTaskService cleaningTaskService;

    @Transactional(readOnly = true)
    public List<Booking> findAll() {
        return bookingRepository.findAll();
    }

    @Transactional(readOnly = true)
    public List<Booking> findInDateRange(LocalDate start, LocalDate end) {
        return bookingRepository.findInDateRange(start, end);
    }

    @Transactional(readOnly = true)
    public Booking findById(Long id) {
        return bookingRepository.findById(id)
                .orElseThrow(() -> new BusinessException("订单不存在: " + id));
    }

    @Transactional(readOnly = true)
    public ConflictResponse checkConflict(Long roomId, LocalDate checkIn, LocalDate checkOut, Long excludeId) {
        if (checkOut == null || checkIn == null || !checkOut.isAfter(checkIn)) {
            ConflictResponse resp = new ConflictResponse();
            resp.setHasConflict(true);
            resp.setMessage("退房日期必须晚于入住日期");
            resp.setConflicts(List.of());
            return resp;
        }

        Room room = roomRepository.findById(roomId)
                .orElseThrow(() -> new BusinessException("房间不存在: " + roomId));

        ConflictResponse resp = new ConflictResponse();
        List<ConflictResponse.ConflictDetail> details = new ArrayList<>();

        List<Booking> conflicts = bookingRepository.findConflicts(
                roomId, checkIn, checkOut, ACTIVE_STATUSES, excludeId);

        for (Booking b : conflicts) {
            ConflictResponse.ConflictDetail d = new ConflictResponse.ConflictDetail();
            d.setBookingId(b.getId());
            d.setOrderNo(b.getOrderNo());
            d.setRoomNumber(room.getRoomNumber());
            d.setRoomName(room.getName());
            d.setChannel(b.getChannel() != null ? b.getChannel().name() : null);
            d.setGuestName(b.getGuestName());
            d.setCheckInDate(b.getCheckInDate().toString());
            d.setCheckOutDate(b.getCheckOutDate().toString());
            details.add(d);
        }

        List<RoomMaintenance> maintenances = maintenanceRepository.findOverlapping(roomId, checkIn, checkOut);
        for (RoomMaintenance m : maintenances) {
            ConflictResponse.ConflictDetail d = new ConflictResponse.ConflictDetail();
            d.setBookingId(-m.getId());
            d.setOrderNo("MAINTENANCE");
            d.setRoomNumber(room.getRoomNumber());
            d.setRoomName(room.getName());
            d.setChannel("MAINTENANCE");
            d.setGuestName(m.getReason() != null ? m.getReason() : "房间维护中");
            d.setCheckInDate(m.getStartDate().toString());
            d.setCheckOutDate(m.getEndDate().plusDays(1).toString());
            details.add(d);
        }

        resp.setHasConflict(!details.isEmpty());
        resp.setMessage(details.isEmpty() ? "无冲突" : "该房间在所选日期已存在有效订单或处于维护期");
        resp.setConflicts(details);
        return resp;
    }

    @Transactional
    public Booking create(BookingRequest req) {
        roomRepository.findById(req.getRoomId())
                .orElseThrow(() -> new BusinessException("房间不存在: " + req.getRoomId()));

        ConflictResponse conflict = checkConflict(req.getRoomId(), req.getCheckInDate(),
                req.getCheckOutDate(), null);
        if (conflict.isHasConflict()) {
            throw new BusinessException("订单冲突: " + conflict.getMessage());
        }

        Booking booking = new Booking();
        booking.setOrderNo(generateOrderNo(req.getChannel()));
        booking.setRoomId(req.getRoomId());
        booking.setChannel(req.getChannel());
        booking.setGuestName(req.getGuestName());
        booking.setGuestPhone(req.getGuestPhone());
        booking.setIdCard(req.getIdCard());
        booking.setCheckInDate(req.getCheckInDate());
        booking.setCheckOutDate(req.getCheckOutDate());
        booking.setStatus(req.getStatus() != null ? req.getStatus() : Enums.BookingStatus.CONFIRMED);
        booking.setTotalAmount(req.getTotalAmount() != null ? req.getTotalAmount() : java.math.BigDecimal.ZERO);
        booking.setNote(req.getNote());

        Booking saved = bookingRepository.save(booking);
        bookingRepository.flush();

        occupyNights(saved);

        if (Boolean.TRUE.equals(req.getAutoAssignCleaner())) {
            cleaningTaskService.createTaskForBooking(saved, true);
        }
        return saved;
    }

    @Transactional
    public Booking update(Long id, BookingRequest req) {
        Booking booking = findById(id);

        boolean dateOrRoomChanged = !booking.getRoomId().equals(req.getRoomId())
                || !booking.getCheckInDate().equals(req.getCheckInDate())
                || !booking.getCheckOutDate().equals(req.getCheckOutDate());

        if (dateOrRoomChanged) {
            ConflictResponse conflict = checkConflict(req.getRoomId(), req.getCheckInDate(),
                    req.getCheckOutDate(), id);
            if (conflict.isHasConflict()) {
                throw new BusinessException("订单冲突: " + conflict.getMessage());
            }
        }

        booking.setRoomId(req.getRoomId());
        booking.setChannel(req.getChannel());
        booking.setGuestName(req.getGuestName());
        booking.setGuestPhone(req.getGuestPhone());
        booking.setIdCard(req.getIdCard());
        booking.setCheckInDate(req.getCheckInDate());
        booking.setCheckOutDate(req.getCheckOutDate());
        if (req.getStatus() != null) {
            booking.setStatus(req.getStatus());
        }
        if (req.getTotalAmount() != null) {
            booking.setTotalAmount(req.getTotalAmount());
        }
        booking.setNote(req.getNote());

        Booking updated = bookingRepository.save(booking);

        if (dateOrRoomChanged) {
            bookingNightRepository.deleteByBookingId(id);
            bookingNightRepository.flush();
            if (ACTIVE_STATUSES.contains(updated.getStatus())) {
                occupyNights(updated);
            }
        } else if (req.getStatus() != null) {
            boolean active = ACTIVE_STATUSES.contains(updated.getStatus());
            boolean wasActive = ACTIVE_STATUSES.contains(findById(id).getStatus());
            if (active && !wasActive) {
                occupyNights(updated);
            } else if (!active && wasActive) {
                bookingNightRepository.deleteByBookingId(id);
            }
        }

        List<com.innflow.entity.CleaningTask> existing = cleaningTaskService.findByBookingId(id);
        boolean hasCheckoutTask = existing.stream()
                .anyMatch(t -> t.getScheduledDate().equals(updated.getCheckOutDate()));
        if (!hasCheckoutTask) {
            cleaningTaskService.createTaskForBooking(updated, true);
        }
        return updated;
    }

    @Transactional
    public Booking updateStatus(Long id, Enums.BookingStatus status) {
        Booking booking = findById(id);
        Enums.BookingStatus old = booking.getStatus();
        if (old == status) {
            return booking;
        }
        booking.setStatus(status);
        Booking updated = bookingRepository.save(booking);

        boolean nowActive = ACTIVE_STATUSES.contains(status);
        boolean wasActive = ACTIVE_STATUSES.contains(old);
        if (nowActive && !wasActive) {
            occupyNights(updated);
        } else if (!nowActive && wasActive) {
            bookingNightRepository.deleteByBookingId(id);
        }

        if (status == Enums.BookingStatus.CHECKED_OUT && old != Enums.BookingStatus.CHECKED_OUT) {
            List<com.innflow.entity.CleaningTask> tasks = cleaningTaskService.findByBookingId(id);
            com.innflow.entity.CleaningTask checkoutTask = tasks.stream()
                    .filter(t -> t.getScheduledDate().equals(updated.getCheckOutDate()))
                    .findFirst().orElse(null);
            if (checkoutTask == null) {
                cleaningTaskService.createTaskForBooking(updated, true);
            }
        }
        return updated;
    }

    @Transactional
    public void delete(Long id) {
        Booking booking = findById(id);
        if (booking.getStatus() == Enums.BookingStatus.CHECKED_IN) {
            throw new BusinessException("入住中的订单不能删除，请先办理退房");
        }
        bookingNightRepository.deleteByBookingId(id);
        bookingRepository.deleteById(id);
    }

    /**
     * 原子占用每一个入住夜。依赖 booking_night(room_id, night_date) 唯一约束，
     * 并发下只有一个事务能插入成功，其余抛 DataIntegrityViolationException，
     * 转成 409 冲突，保证同一间房同一晚绝不会被两单同时占住。
     */
    private void occupyNights(Booking booking) {
        List<BookingNight> nights = new ArrayList<>();
        LocalDate cursor = booking.getCheckInDate();
        while (cursor.isBefore(booking.getCheckOutDate())) {
            nights.add(new BookingNight(booking.getRoomId(), cursor, booking.getId()));
            cursor = cursor.plusDays(1);
        }
        try {
            bookingNightRepository.saveAll(nights);
            bookingNightRepository.flush();
        } catch (DataIntegrityViolationException e) {
            throw new BusinessException(409,
                    "该房间在所选日期已被其他订单占用（同房同晚不可重复预订）");
        }
    }

    private String generateOrderNo(Enums.Channel channel) {
        String prefix = channel != null ? channel.name().substring(0, 2) : "OT";
        String ts = java.time.format.DateTimeFormatter.ofPattern("yyyyMMddHHmmss").format(LocalDateTime.now());
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase();
        return prefix + ts + suffix;
    }
}
