package com.innflow.controller;

import com.innflow.common.Enums;
import com.innflow.common.Result;
import com.innflow.dto.BookingRequest;
import com.innflow.dto.ConflictResponse;
import com.innflow.entity.Booking;
import com.innflow.service.BookingService;
import com.innflow.service.RoomService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/bookings")
@RequiredArgsConstructor
public class BookingController {

    private final BookingService bookingService;
    private final RoomService roomService;

    @GetMapping
    public Result<List<Booking>> list(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate start,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate end) {
        if (start != null && end != null) {
            return Result.success(bookingService.findInDateRange(start, end));
        }
        return Result.success(bookingService.findAll());
    }

    @GetMapping("/{id}")
    public Result<Booking> get(@PathVariable Long id) {
        return Result.success(bookingService.findById(id));
    }

    @PostMapping
    public Result<Booking> create(@Valid @RequestBody BookingRequest req) {
        return Result.success(bookingService.create(req));
    }

    @PutMapping("/{id}")
    public Result<Booking> update(@PathVariable Long id, @Valid @RequestBody BookingRequest req) {
        return Result.success(bookingService.update(id, req));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        bookingService.delete(id);
        return Result.success();
    }

    @PatchMapping("/{id}/status")
    public Result<Booking> updateStatus(@PathVariable Long id, @RequestParam Enums.BookingStatus status) {
        return Result.success(bookingService.updateStatus(id, status));
    }

    @GetMapping("/conflict-check")
    public Result<ConflictResponse> checkConflict(
            @RequestParam Long roomId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkIn,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkOut,
            @RequestParam(required = false) Long excludeId) {
        return Result.success(bookingService.checkConflict(roomId, checkIn, checkOut, excludeId));
    }

    @GetMapping("/calendar")
    public Result<?> calendar(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate start,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate end) {
        return Result.success(roomService.getCalendar(start, end));
    }
}
