package com.innflow.service;

import com.innflow.domain.Channel;
import com.innflow.domain.Room;
import com.innflow.dto.BookingRequest;
import com.innflow.repository.BookingRepository;
import com.innflow.repository.RoomRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 并发冲突检测测试：验证「冲突检测 + 写入」在同一事务内经悲观行锁串行化后，
 * 两个线程同时给同一房间录入日期重叠订单时，仅有一单成功，杜绝重复预订。
 */
@SpringBootTest
class BookingConcurrencyTest {

    @Autowired
    private BookingService bookingService;
    @Autowired
    private RoomRepository roomRepository;
    @Autowired
    private BookingRepository bookingRepository;

    private Long roomId;

    @BeforeEach
    void setup() {
        Room room = new Room();
        room.setName("并发房-" + System.nanoTime());
        room.setRoomType("大床房");
        room.setPricePerNight(new BigDecimal("300"));
        roomId = roomRepository.save(room).getId();
    }

    private BookingRequest req(String in, String out) {
        BookingRequest r = new BookingRequest();
        r.setRoomId(roomId);
        r.setChannel(Channel.MEITUAN);
        r.setGuestName("并发客");
        r.setCheckIn(LocalDate.parse(in));
        r.setCheckOut(LocalDate.parse(out));
        r.setAmount(new BigDecimal("300"));
        return r;
    }

    @Test
    void concurrentOverlappingBookingsOnlyOneSucceeds() throws Exception {
        int threads = 8;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(threads);
        AtomicInteger success = new AtomicInteger();
        AtomicInteger rejected = new AtomicInteger();

        for (int i = 0; i < threads; i++) {
            pool.submit(() -> {
                try {
                    start.await();
                    // 所有线程录入与 [09-01, 09-05) 重叠的区间
                    bookingService.create(req("2026-09-01", "2026-09-05"));
                    success.incrementAndGet();
                } catch (Exception e) {
                    // 冲突或加锁失败均视为被拒
                    rejected.incrementAndGet();
                } finally {
                    done.countDown();
                }
            });
        }
        start.countDown();
        assertTrue(done.await(30, TimeUnit.SECONDS), "并发任务未在超时内完成");
        pool.shutdownNow();

        // 核心断言：无论并发多少，最终该房间该区间只落一单
        long persisted = bookingRepository.findConflicts(
                roomId, LocalDate.parse("2026-09-01"), LocalDate.parse("2026-09-05"), null).size();
        assertEquals(1, persisted, "同房同区间应只有一条订单落库");
        assertEquals(1, success.get(), "应恰好一个线程写入成功");
        assertEquals(threads - 1, rejected.get(), "其余线程应全部被拒");
    }
}
