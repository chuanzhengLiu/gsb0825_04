package com.innflow.service;

import com.innflow.domain.Booking;
import com.innflow.domain.BookingStatus;
import com.innflow.dto.BookingRequest;
import com.innflow.dto.ConflictCheckResult;
import com.innflow.repository.BookingRepository;
import com.innflow.repository.RoomRepository;
import com.innflow.web.ConflictException;
import com.innflow.web.NotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

/**
 * 订单服务，含系统核心能力——房态冲突检测。
 *
 * 冲突定义：同一间房，日期区间存在重叠即视为冲突。
 * 采用 [checkIn, checkOut) 左闭右开语义：退房日当天可被下一位客人入住，不算冲突。
 * 两个区间 [a1,a2) 与 [b1,b2) 重叠的充要条件是 a1 < b2 且 a2 > b1。
 */
@Service
public class BookingService {

    private final BookingRepository bookingRepository;
    private final RoomRepository roomRepository;
    private final CleaningService cleaningService;

    public BookingService(BookingRepository bookingRepository,
                          RoomRepository roomRepository,
                          CleaningService cleaningService) {
        this.bookingRepository = bookingRepository;
        this.roomRepository = roomRepository;
        this.cleaningService = cleaningService;
    }

    /** 仅做冲突预检，不落库。供前端录入前提示使用。 */
    @Transactional(readOnly = true)
    public ConflictCheckResult checkConflict(Long roomId, LocalDate checkIn, LocalDate checkOut, Long excludeId) {
        validateDates(checkIn, checkOut);
        List<Booking> conflicts = bookingRepository.findConflicts(roomId, checkIn, checkOut, excludeId);
        return new ConflictCheckResult(!conflicts.isEmpty(), conflicts);
    }

    /**
     * 录入订单。若与既有订单冲突则拒绝（抛 ConflictException -> HTTP 409）。
     *
     * 并发闭环：在同一事务内先对 room 行加悲观写锁（SELECT ... FOR UPDATE），
     * 再做冲突检测与写入。同一房间的并发写事务会在此处串行——后到的事务必须等先到的
     * 事务提交/回滚后才能拿到行锁，其冲突检测的首次一致性读即可看到已提交的订单，
     * 从而彻底避免「两单同时通过预检、双双写入」的重复预订。
     * 行锁随事务提交才释放，解决了 synchronized 在事务提交前就释放锁的时序漏洞，
     * 也不依赖单 JVM（多线程 / 多实例均有效）。
     */
    @Transactional
    public Booking create(BookingRequest req) {
        // 加行锁的同时校验房间存在；锁将持有至事务结束
        roomRepository.findByIdForUpdate(req.getRoomId())
                .orElseThrow(() -> new NotFoundException("房间不存在: id=" + req.getRoomId()));
        validateDates(req.getCheckIn(), req.getCheckOut());

        List<Booking> conflicts =
                bookingRepository.findConflicts(req.getRoomId(), req.getCheckIn(), req.getCheckOut(), null);
        if (!conflicts.isEmpty()) {
            throw new ConflictException(buildConflictMessage(conflicts));
        }

        Booking b = new Booking();
        b.setRoomId(req.getRoomId());
        b.setChannel(req.getChannel());
        b.setChannelOrderNo(req.getChannelOrderNo());
        b.setGuestName(req.getGuestName());
        b.setGuestPhone(req.getGuestPhone());
        b.setCheckIn(req.getCheckIn());
        b.setCheckOut(req.getCheckOut());
        b.setAmount(req.getAmount());
        b.setStatus(BookingStatus.BOOKED);
        return bookingRepository.save(b);
    }

    @Transactional(readOnly = true)
    public List<Booking> findAll() {
        return bookingRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Booking get(Long id) {
        return bookingRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("订单不存在: id=" + id));
    }

    /**
     * 变更订单状态。退房（CHECKED_OUT）时自动生成清洁任务。
     */
    @Transactional
    public Booking updateStatus(Long id, BookingStatus status) {
        Booking b = get(id);
        b.setStatus(status);
        bookingRepository.save(b);
        if (status == BookingStatus.CHECKED_OUT) {
            cleaningService.generateForCheckout(b);
        }
        return b;
    }

    @Transactional
    public Booking cancel(Long id) {
        return updateStatus(id, BookingStatus.CANCELLED);
    }

    private void validateDates(LocalDate checkIn, LocalDate checkOut) {
        if (checkIn == null || checkOut == null) {
            throw new IllegalArgumentException("入住/退房日期不能为空");
        }
        if (!checkOut.isAfter(checkIn)) {
            throw new IllegalArgumentException("退房日期必须晚于入住日期");
        }
    }

    private String buildConflictMessage(List<Booking> conflicts) {
        StringBuilder sb = new StringBuilder("房态冲突：该房间在所选日期已存在订单 -> ");
        for (Booking c : conflicts) {
            sb.append('[')
              .append(c.getChannel().getLabel()).append(' ')
              .append(c.getCheckIn()).append('~').append(c.getCheckOut())
              .append("] ");
        }
        return sb.toString().trim();
    }
}
