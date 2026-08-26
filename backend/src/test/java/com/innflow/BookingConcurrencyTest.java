package com.innflow;

import com.innflow.common.Enums;
import com.innflow.dto.BookingRequest;
import com.innflow.entity.Booking;
import com.innflow.entity.BookingNight;
import com.innflow.repository.BookingNightRepository;
import com.innflow.repository.BookingRepository;
import com.innflow.service.BookingService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
class BookingConcurrencyTest {

    @Autowired
    private BookingService bookingService;

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private BookingNightRepository bookingNightRepository;

    private static final Long TEST_ROOM_ID = 6L;
    private static final LocalDate CHECK_IN = LocalDate.of(2030, 7, 1);
    private static final LocalDate CHECK_OUT = LocalDate.of(2030, 7, 3);

    @BeforeEach
    void cleanUp() {
        bookingNightRepository.deleteAll();
        bookingRepository.findAll().stream()
                .filter(b -> TEST_ROOM_ID.equals(b.getRoomId())
                        && !CHECK_IN.isBefore(b.getCheckInDate())
                        && !CHECK_OUT.isAfter(b.getCheckOutDate()))
                .forEach(b -> bookingRepository.deleteById(b.getId()));
    }

    @AfterEach
    void tearDown() {
        bookingNightRepository.deleteAll();
        bookingRepository.findAll().stream()
                .filter(b -> TEST_ROOM_ID.equals(b.getRoomId())
                        && !CHECK_IN.isBefore(b.getCheckInDate())
                        && !CHECK_OUT.isAfter(b.getCheckOutDate()))
                .forEach(b -> bookingRepository.deleteById(b.getId()));
    }

    @Test
    void concurrentBookings_sameRoomSameNight_onlyOneSucceeds() throws Exception {
        int threadCount = 15;
        ExecutorService pool = Executors.newFixedThreadPool(threadCount);
        CountDownLatch ready = new CountDownLatch(threadCount);
        CountDownLatch startGun = new CountDownLatch(1);
        CountDownLatch allDone = new CountDownLatch(threadCount);

        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger conflictCount = new AtomicInteger(0);
        List<String> outcomes = Collections.synchronizedList(new ArrayList<>());

        List<Future<?>> futures = new ArrayList<>();
        for (int i = 0; i < threadCount; i++) {
            final int idx = i;
            futures.add(pool.submit(() -> {
                try {
                    ready.countDown();
                    startGun.await();
                    BookingRequest req = buildRequest(idx);
                    bookingService.create(req);
                    successCount.incrementAndGet();
                    outcomes.add("SUCCESS#" + idx);
                } catch (Exception e) {
                    conflictCount.incrementAndGet();
                    outcomes.add("CONFLICT#" + idx + ":" + e.getMessage());
                } finally {
                    allDone.countDown();
                }
            }));
        }

        ready.await();
        startGun.countDown();
        allDone.await();
        pool.shutdown();

        System.out.println("===== 并发抢房结果 =====");
        outcomes.forEach(System.out::println);
        System.out.println("成功: " + successCount.get() + ", 冲突: " + conflictCount.get());

        assertEquals(1, successCount.get(),
                "并发下必须只有一单成功，实际成功 " + successCount.get());
        assertEquals(threadCount - 1, conflictCount.get(),
                "其余请求必须返回冲突，实际冲突 " + conflictCount.get());

        List<Booking> bookings = bookingRepository.findInDateRange(CHECK_IN, CHECK_OUT).stream()
                .filter(b -> TEST_ROOM_ID.equals(b.getRoomId()))
                .toList();
        assertEquals(1, bookings.size(), "数据库中只能有一条该房该时段的有效订单");

        List<BookingNight> nights = bookingNightRepository.findAll().stream()
                .filter(n -> TEST_ROOM_ID.equals(n.getRoomId()))
                .toList();
        long distinctNights = nights.stream().map(BookingNight::getNightDate).distinct().count();
        assertEquals(2, nights.size(), "应占用 2 个入住夜(7/1、7/2)");
        assertEquals(2, distinctNights, "每个入住夜只能有一条记录(唯一约束生效)");
        assertTrue(nights.stream().allMatch(n -> n.getBookingId().equals(bookings.get(0).getId())),
                "所有占房夜必须归属于唯一成功的订单");
    }

    private BookingRequest buildRequest(int idx) {
        BookingRequest req = new BookingRequest();
        req.setRoomId(TEST_ROOM_ID);
        req.setChannel(idx % 2 == 0 ? Enums.Channel.MEITUAN : Enums.Channel.CTRIP);
        req.setGuestName("并发客人" + idx);
        req.setGuestPhone("1390000" + String.format("%04d", idx));
        req.setCheckInDate(CHECK_IN);
        req.setCheckOutDate(CHECK_OUT);
        req.setTotalAmount(java.math.BigDecimal.valueOf(800));
        req.setAutoAssignCleaner(false);
        return req;
    }
}
