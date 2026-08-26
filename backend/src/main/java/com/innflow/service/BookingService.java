package com.innflow.service;

import com.innflow.dto.Mappers;
import com.innflow.dto.OrderRequest;
import com.innflow.exception.BusinessException;
import com.innflow.exception.ConflictException;
import com.innflow.exception.NotFoundException;
import com.innflow.model.Booking;
import com.innflow.model.BookingChannel;
import com.innflow.model.BookingStatus;
import com.innflow.model.Room;
import com.innflow.repository.BookingNightRepository;
import com.innflow.repository.BookingRepository;
import com.innflow.repository.RoomRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Date;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

@Service
public class BookingService {

    private final BookingRepository bookingRepository;
    private final BookingNightRepository bookingNightRepository;
    private final RoomRepository roomRepository;
    private final TaskService taskService;
    private final JdbcTemplate jdbcTemplate;

    public BookingService(BookingRepository bookingRepository, BookingNightRepository bookingNightRepository,
                          RoomRepository roomRepository, TaskService taskService, JdbcTemplate jdbcTemplate) {
        this.bookingRepository = bookingRepository;
        this.bookingNightRepository = bookingNightRepository;
        this.roomRepository = roomRepository;
        this.taskService = taskService;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> list(Long roomId, BookingChannel channel, BookingStatus status,
                                          LocalDate start, LocalDate end) {
        Specification<Booking> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (roomId != null) {
                predicates.add(cb.equal(root.get("room").get("id"), roomId));
            }
            if (channel != null) {
                predicates.add(cb.equal(root.get("channel"), channel));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (start != null) {
                predicates.add(cb.greaterThan(root.get("checkOutDate"), start));
            }
            if (end != null) {
                predicates.add(cb.lessThan(root.get("checkInDate"), end.plusDays(1)));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        return bookingRepository.findAll(spec).stream()
                .sorted(Comparator.comparing(Booking::getCheckInDate).reversed()
                        .thenComparing(Comparator.comparing(Booking::getId).reversed()))
                .map(Mappers::toMap)
                .toList();
    }

    @Transactional
    public Map<String, Object> create(OrderRequest req) {
        validateDates(req.getCheckInDate(), req.getCheckOutDate());
        Room room = roomRepository.findById(req.getRoomId())
                .orElseThrow(() -> new NotFoundException("房间不存在"));
        List<Booking> conflicts = bookingRepository.findOverlapping(room.getId(), req.getCheckInDate(), req.getCheckOutDate());
        if (!conflicts.isEmpty()) {
            throw conflict(conflicts);
        }
        Booking b = new Booking();
        applyRequest(b, req, room);
        b.setStatus(BookingStatus.CONFIRMED);
        Booking saved = bookingRepository.save(b);
        // 间夜占用于同一事务内写入，唯一约束冲突即并发撞单
        syncNightsAtomically(saved, null);
        return Mappers.toMap(saved);
    }

    @Transactional
    public Map<String, Object> update(Long id, OrderRequest req) {
        validateDates(req.getCheckInDate(), req.getCheckOutDate());
        Booking b = bookingRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("订单不存在"));
        Room room = roomRepository.findById(req.getRoomId())
                .orElseThrow(() -> new NotFoundException("房间不存在"));
        List<Booking> conflicts = bookingRepository.findOverlapping(room.getId(), req.getCheckInDate(), req.getCheckOutDate())
                .stream()
                .filter(other -> !other.getId().equals(id))
                .toList();
        if (!conflicts.isEmpty()) {
            throw conflict(conflicts);
        }
        applyRequest(b, req, room);
        Booking saved = bookingRepository.save(b);
        syncNightsAtomically(saved, id);
        return Mappers.toMap(saved);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> checkConflict(Long roomId, LocalDate checkIn, LocalDate checkOut, Long excludeId) {
        validateDates(checkIn, checkOut);
        List<Booking> conflicts = bookingRepository.findOverlapping(roomId, checkIn, checkOut).stream()
                .filter(other -> excludeId == null || !other.getId().equals(excludeId))
                .toList();
        return Map.of(
                "conflict", !conflicts.isEmpty(),
                "conflicts", conflicts.stream().map(Mappers::toMap).toList()
        );
    }

    @Transactional
    public Map<String, Object> checkin(Long id) {
        Booking b = bookingRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("订单不存在"));
        if (b.getStatus() != BookingStatus.CONFIRMED) {
            throw new BusinessException("仅已确认订单可办理入住");
        }
        b.setStatus(BookingStatus.CHECKED_IN);
        return Mappers.toMap(bookingRepository.save(b));
    }

    @Transactional
    public Map<String, Object> checkout(Long id) {
        Booking b = bookingRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("订单不存在"));
        if (b.getStatus() != BookingStatus.CHECKED_IN) {
            throw new BusinessException("仅入住中订单可办理退房");
        }
        b.setStatus(BookingStatus.CHECKED_OUT);
        Booking saved = bookingRepository.save(b);
        taskService.createCheckoutTask(saved);
        return Mappers.toMap(saved);
    }

    @Transactional
    public Map<String, Object> cancel(Long id) {
        Booking b = bookingRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("订单不存在"));
        if (b.getStatus() == BookingStatus.CHECKED_OUT || b.getStatus() == BookingStatus.CANCELLED) {
            throw new BusinessException("当前状态不可取消");
        }
        b.setStatus(BookingStatus.CANCELLED);
        Booking saved = bookingRepository.save(b);
        bookingNightRepository.deleteByBookingId(id);
        return Mappers.toMap(saved);
    }

    @Transactional
    public void delete(Long id) {
        if (!bookingRepository.existsById(id)) {
            throw new NotFoundException("订单不存在");
        }
        bookingNightRepository.deleteByBookingId(id);
        bookingRepository.deleteById(id);
    }

    private void validateDates(LocalDate checkIn, LocalDate checkOut) {
        if (checkIn == null || checkOut == null) {
            throw new BusinessException("入住与退房日期不能为空");
        }
        if (!checkOut.isAfter(checkIn)) {
            throw new BusinessException("退房日期必须晚于入住日期");
        }
    }

    private ConflictException conflict(List<Booking> conflicts) {
        return new ConflictException("房态冲突", conflicts.stream().map(Mappers::toMap).toList());
    }

    /**
     * 以 (room_id, night) 唯一约束为最终防线重建订单占用的间夜。
     * 间夜写入走 JdbcTemplate 而非 Hibernate Session：唯一约束冲突时不会污染
     * 持久化上下文，可以安全地查询冲突订单后返回 409，随后整个事务回滚。
     */
    private void syncNightsAtomically(Booking booking, Long excludeId) {
        bookingNightRepository.deleteByBookingId(booking.getId());
        bookingNightRepository.flush();
        if (booking.getStatus() == BookingStatus.CANCELLED) {
            return;
        }
        try {
            for (LocalDate night = booking.getCheckInDate(); night.isBefore(booking.getCheckOutDate()); night = night.plusDays(1)) {
                jdbcTemplate.update("INSERT INTO booking_nights (booking_id, room_id, night) VALUES (?, ?, ?)",
                        booking.getId(), booking.getRoom().getId(), Date.valueOf(night));
            }
        } catch (DuplicateKeyException e) {
            throw conflict(bookingRepository
                    .findOverlapping(booking.getRoom().getId(), booking.getCheckInDate(), booking.getCheckOutDate())
                    .stream()
                    .filter(other -> excludeId == null || !other.getId().equals(excludeId))
                    .toList());
        }
    }

    private void applyRequest(Booking b, OrderRequest req, Room room) {
        b.setRoom(room);
        b.setChannel(req.getChannel());
        b.setChannelOrderNo(req.getChannelOrderNo());
        b.setGuestName(req.getGuestName());
        b.setGuestPhone(req.getGuestPhone());
        b.setGuestCount(req.getGuestCount());
        b.setCheckInDate(req.getCheckInDate());
        b.setCheckOutDate(req.getCheckOutDate());
        b.setTotalAmount(req.getTotalAmount());
        b.setNote(req.getNote());
    }
}
