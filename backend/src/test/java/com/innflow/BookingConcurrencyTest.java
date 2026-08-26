package com.innflow;

import com.innflow.model.Booking;
import com.innflow.repository.BookingNightRepository;
import com.innflow.repository.BookingRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * 并发撞单测试：多个请求同时抢同一间房同一晚，
 * 依赖 (room_id, night) 唯一约束兜底，最终只能成交一单，其余全部 409。
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("h2")
class BookingConcurrencyTest {

    private static final int THREADS = 8;

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private BookingNightRepository bookingNightRepository;

    @Test
    void concurrentBookingSameRoomSameNights_onlyOneSucceeds() throws Exception {
        // 准备一间专用测试房
        Map<String, Object> roomReq = new HashMap<>();
        roomReq.put("name", "并发测试房");
        roomReq.put("type", "大床房");
        roomReq.put("floor", 9);
        roomReq.put("pricePerNight", 199);
        roomReq.put("capacity", 2);
        roomReq.put("maintenance", false);
        ResponseEntity<Map> roomResp = restTemplate.postForEntity("/api/rooms", roomReq, Map.class);
        assertEquals(HttpStatus.OK, roomResp.getStatusCode());
        Long roomId = ((Number) roomResp.getBody().get("id")).longValue();

        LocalDate checkIn = LocalDate.now().plusDays(60);
        LocalDate checkOut = checkIn.plusDays(2);

        // 所有线程就绪后同时放行，最大化并发撞单概率
        ExecutorService pool = Executors.newFixedThreadPool(THREADS);
        CountDownLatch ready = new CountDownLatch(THREADS);
        CountDownLatch gun = new CountDownLatch(1);
        List<Future<ResponseEntity<Map>>> futures = new ArrayList<>();
        for (int i = 0; i < THREADS; i++) {
            int idx = i;
            futures.add(pool.submit(() -> {
                ready.countDown();
                gun.await(5, TimeUnit.SECONDS);
                Map<String, Object> req = new HashMap<>();
                req.put("roomId", roomId);
                req.put("channel", "MEITUAN");
                req.put("channelOrderNo", "MT-CONCURRENT-" + idx);
                req.put("guestName", "并发客人" + idx);
                req.put("guestPhone", "1380000000" + idx);
                req.put("guestCount", 2);
                req.put("checkInDate", checkIn.toString());
                req.put("checkOutDate", checkOut.toString());
                req.put("totalAmount", 398);
                return restTemplate.postForEntity("/api/orders", req, Map.class);
            }));
        }
        ready.await(10, TimeUnit.SECONDS);
        gun.countDown();

        int ok = 0;
        int conflict = 0;
        int other = 0;
        for (Future<ResponseEntity<Map>> future : futures) {
            ResponseEntity<Map> resp = future.get(30, TimeUnit.SECONDS);
            if (resp.getStatusCode() == HttpStatus.OK) {
                ok++;
            } else if (resp.getStatusCode() == HttpStatus.CONFLICT) {
                conflict++;
                Map body = resp.getBody();
                assertNotNull(body);
                assertEquals("房态冲突", body.get("message"));
                assertFalse(((List<?>) body.get("conflicts")).isEmpty(), "409 必须携带冲突订单明细");
            } else {
                other++;
            }
        }
        pool.shutdownNow();

        assertEquals(1, ok, "并发下只能成交一单");
        assertEquals(THREADS - 1, conflict, "其余请求必须全部返回 409 冲突");
        assertEquals(0, other, "不应出现 409/200 之外的状态");

        // 数据库层一致性：该房该区间只有一单，且间夜占用恰好等于成交单的间夜数
        List<Booking> bookings = bookingRepository.findOverlapping(roomId, checkIn, checkOut);
        assertEquals(1, bookings.size());
        assertEquals(2, bookingNightRepository.countByBookingId(bookings.get(0).getId()));
    }
}
