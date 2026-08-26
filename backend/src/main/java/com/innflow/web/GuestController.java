package com.innflow.web;

import com.innflow.domain.Guest;
import com.innflow.service.GuestService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/guests")
public class GuestController {

    private final GuestService guestService;

    public GuestController(GuestService guestService) {
        this.guestService = guestService;
    }

    @GetMapping
    public List<Guest> list() {
        return guestService.findAll();
    }

    /** 入住人登记（对接公安旅业系统接口预留）。 */
    @PostMapping
    public ResponseEntity<Guest> register(@Valid @RequestBody Guest guest) {
        guest.setId(null);
        return ResponseEntity.status(HttpStatus.CREATED).body(guestService.register(guest));
    }
}
