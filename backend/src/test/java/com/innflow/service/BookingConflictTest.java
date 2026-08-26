package com.innflow.service;

import com.innflow.domain.*;
import com.innflow.dto.BookingRequest;
import com.innflow.repository.RoomRepository;
import com.innflow.web.ConflictException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 房态冲突检测核心测试：验证同房同日不可重复预订、边界（退房日=下一入住日）不算冲突等。
 */
@SpringBootTest
class BookingConflictTest {

    @Autowired
    private BookingService bookingService;
    @Autowired
    private RoomRepository roomRepository;

    private Long roomId;

    @BeforeEach
    void setup() {
        Room room = new Room();
        room.setName("测试房-" + System.nanoTime());
        room.setRoomType("大床房");
        room.setPricePerNight(new BigDecimal("300"));
        roomId = roomRepository.save(room).getId();
    }

    private BookingRequest req(String in, String out) {
        BookingRequest r = new BookingRequest();
        r.setRoomId(roomId);
        r.setChannel(Channel.MEITUAN);
        r.setGuestName("张三");
        r.setCheckIn(LocalDate.parse(in));
        r.setCheckOut(LocalDate.parse(out));
        r.setAmount(new BigDecimal("300"));
        return r;
    }

    @Test
    void overlappingBookingRejected() {
        bookingService.create(req("2026-09-01", "2026-09-05"));
        // 完全包含在已有区间内
        assertThrows(ConflictException.class,
                () -> bookingService.create(req("2026-09-02", "2026-09-03")));
        // 部分重叠（前段）
        assertThrows(ConflictException.class,
                () -> bookingService.create(req("2026-08-30", "2026-09-02")));
        // 部分重叠（后段）
        assertThrows(ConflictException.class,
                () -> bookingService.create(req("2026-09-04", "2026-09-08")));
    }

    @Test
    void adjacentBookingAllowed() {
        bookingService.create(req("2026-09-01", "2026-09-05"));
        // 退房日=下一入住日，左闭右开语义下不冲突
        assertDoesNotThrow(() -> bookingService.create(req("2026-09-05", "2026-09-08")));
        // 结束正好等于已有开始，也不冲突
        assertDoesNotThrow(() -> bookingService.create(req("2026-08-28", "2026-09-01")));
    }

    @Test
    void cancelledBookingDoesNotBlock() {
        Booking first = bookingService.create(req("2026-10-01", "2026-10-05"));
        bookingService.cancel(first.getId());
        assertDoesNotThrow(() -> bookingService.create(req("2026-10-02", "2026-10-04")));
    }

    @Test
    void checkConflictPreview() {
        bookingService.create(req("2026-11-01", "2026-11-03"));
        assertTrue(bookingService.checkConflict(roomId,
                LocalDate.parse("2026-11-02"), LocalDate.parse("2026-11-04"), null).isConflict());
        assertFalse(bookingService.checkConflict(roomId,
                LocalDate.parse("2026-11-03"), LocalDate.parse("2026-11-05"), null).isConflict());
    }

    @Test
    void invalidDateRangeRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> bookingService.create(req("2026-09-05", "2026-09-05")));
        assertThrows(IllegalArgumentException.class,
                () -> bookingService.create(req("2026-09-06", "2026-09-05")));
    }
}
