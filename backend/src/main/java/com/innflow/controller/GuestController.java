package com.innflow.controller;

import com.innflow.common.Result;
import com.innflow.dto.GuestRequest;
import com.innflow.entity.Guest;
import com.innflow.service.GuestService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/guests")
@RequiredArgsConstructor
public class GuestController {

    private final GuestService guestService;

    @GetMapping
    public Result<List<Guest>> list(@RequestParam(required = false) Long bookingId) {
        if (bookingId != null) {
            return Result.success(guestService.findByBooking(bookingId));
        }
        return Result.success(guestService.findAll());
    }

    @GetMapping("/{id}")
    public Result<Guest> get(@PathVariable Long id) {
        return Result.success(guestService.findById(id));
    }

    @PostMapping
    public Result<Guest> create(@Valid @RequestBody GuestRequest req) {
        return Result.success(guestService.create(req));
    }

    @PutMapping("/{id}")
    public Result<Guest> update(@PathVariable Long id, @Valid @RequestBody GuestRequest req) {
        return Result.success(guestService.update(id, req));
    }

    @PostMapping("/{id}/sync-police")
    public Result<Guest> syncPolice(@PathVariable Long id) {
        return Result.success(guestService.syncToPolice(id));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        guestService.delete(id);
        return Result.success();
    }
}
