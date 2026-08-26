package com.innflow.controller;

import com.innflow.entity.Guest;
import com.innflow.service.GuestService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/guests")
public class GuestController {

    private final GuestService guestService;

    public GuestController(GuestService guestService) {
        this.guestService = guestService;
    }

    @GetMapping
    public List<Map<String, Object>> list(HttpServletRequest request) {
        CurrentUserUtil.requireManager(request);
        return guestService.list();
    }

    /** 入住人登记 */
    @PostMapping
    public Guest register(@RequestBody Guest guest, HttpServletRequest request) {
        CurrentUserUtil.requireManager(request);
        guest.setId(null);
        return guestService.register(guest);
    }

    /** 推送公安旅业系统（接口预留） */
    @PostMapping("/{id}/sync-police")
    public Guest syncPolice(@PathVariable Long id, HttpServletRequest request) {
        CurrentUserUtil.requireManager(request);
        return guestService.syncPolice(id);
    }
}
