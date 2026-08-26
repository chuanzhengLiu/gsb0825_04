package com.innflow.controller;

import com.innflow.dto.OrderRequest;
import com.innflow.model.BookingChannel;
import com.innflow.model.BookingStatus;
import com.innflow.service.BookingService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final BookingService bookingService;

    public OrderController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @GetMapping
    public List<Map<String, Object>> list(
            @RequestParam(required = false) Long roomId,
            @RequestParam(required = false) BookingChannel channel,
            @RequestParam(required = false) BookingStatus status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate start,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate end) {
        return bookingService.list(roomId, channel, status, start, end);
    }

    @PostMapping
    public Map<String, Object> create(@Valid @RequestBody OrderRequest req) {
        return bookingService.create(req);
    }

    @GetMapping("/check-conflict")
    public Map<String, Object> checkConflict(
            @RequestParam Long roomId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkIn,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkOut,
            @RequestParam(required = false) Long excludeId) {
        return bookingService.checkConflict(roomId, checkIn, checkOut, excludeId);
    }

    @PutMapping("/{id}")
    public Map<String, Object> update(@PathVariable Long id, @Valid @RequestBody OrderRequest req) {
        return bookingService.update(id, req);
    }

    @PostMapping("/{id}/checkin")
    public Map<String, Object> checkin(@PathVariable Long id) {
        return bookingService.checkin(id);
    }

    @PostMapping("/{id}/checkout")
    public Map<String, Object> checkout(@PathVariable Long id) {
        return bookingService.checkout(id);
    }

    @PostMapping("/{id}/cancel")
    public Map<String, Object> cancel(@PathVariable Long id) {
        return bookingService.cancel(id);
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id) {
        bookingService.delete(id);
    }
}
