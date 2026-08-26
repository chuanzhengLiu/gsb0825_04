package com.innflow.web;

import com.innflow.domain.Booking;
import com.innflow.domain.BookingStatus;
import com.innflow.dto.BookingRequest;
import com.innflow.dto.ConflictCheckResult;
import com.innflow.service.BookingService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @GetMapping
    public List<Booking> list() {
        return bookingService.findAll();
    }

    @GetMapping("/{id}")
    public Booking get(@PathVariable Long id) {
        return bookingService.get(id);
    }

    /** 录入订单；冲突时返回 409。 */
    @PostMapping
    public ResponseEntity<Booking> create(@Valid @RequestBody BookingRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(bookingService.create(req));
    }

    /** 录入前冲突预检，前端提示用。 */
    @GetMapping("/check-conflict")
    public ConflictCheckResult checkConflict(@RequestParam Long roomId,
                                             @RequestParam LocalDate checkIn,
                                             @RequestParam LocalDate checkOut,
                                             @RequestParam(required = false) Long excludeId) {
        return bookingService.checkConflict(roomId, checkIn, checkOut, excludeId);
    }

    @PatchMapping("/{id}/status")
    public Booking updateStatus(@PathVariable Long id, @RequestBody Map<String, String> body) {
        return bookingService.updateStatus(id, BookingStatus.valueOf(body.get("status")));
    }

    @PostMapping("/{id}/cancel")
    public Booking cancel(@PathVariable Long id) {
        return bookingService.cancel(id);
    }
}
