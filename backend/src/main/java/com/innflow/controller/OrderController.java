package com.innflow.controller;

import com.innflow.common.AuthUser;
import com.innflow.entity.BookingOrder;
import com.innflow.service.OrderService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @GetMapping
    public List<Map<String, Object>> list(@RequestParam(required = false) String channel,
                                          @RequestParam(required = false) String status,
                                          @RequestParam(required = false) Long roomId,
                                          @RequestParam(required = false) String keyword) {
        return orderService.list(channel, status, roomId, keyword);
    }

    /**
     * 冲突预检查：录入订单时前端实时调用，自动识别同房同日重复预订/封房冲突。
     */
    @PostMapping("/conflict-check")
    public Map<String, Object> conflictCheck(@RequestBody Map<String, Object> body) {
        Long roomId = body.get("roomId") == null ? null : Long.valueOf(body.get("roomId").toString());
        LocalDate checkIn = parseDate(body.get("checkInDate"));
        LocalDate checkOut = parseDate(body.get("checkOutDate"));
        Long excludeId = body.get("excludeId") == null ? null : Long.valueOf(body.get("excludeId").toString());
        List<Map<String, Object>> conflicts = new java.util.ArrayList<>();
        if (roomId != null && checkIn != null && checkOut != null && checkOut.isAfter(checkIn)) {
            conflicts = orderService.detectConflicts(roomId, checkIn, checkOut, excludeId);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("hasConflict", !conflicts.isEmpty());
        result.put("conflicts", conflicts);
        return result;
    }

    @PostMapping
    public Object create(@RequestBody BookingOrder order, HttpServletRequest request) {
        AuthUser actor = CurrentUserUtil.requireManager(request);
        return orderService.create(order, actor);
    }

    @PutMapping("/{id}")
    public Object update(@PathVariable Long id, @RequestBody BookingOrder patch, HttpServletRequest request) {
        AuthUser actor = CurrentUserUtil.requireManager(request);
        return orderService.update(id, patch, actor);
    }

    @PostMapping("/{id}/check-in")
    public Object checkIn(@PathVariable Long id, HttpServletRequest request) {
        CurrentUserUtil.requireManager(request);
        return orderService.checkIn(id);
    }

    @PostMapping("/{id}/check-out")
    public Object checkOut(@PathVariable Long id, HttpServletRequest request) {
        CurrentUserUtil.requireManager(request);
        return orderService.checkOut(id);
    }

    @PostMapping("/{id}/cancel")
    public Object cancel(@PathVariable Long id, HttpServletRequest request) {
        CurrentUserUtil.requireManager(request);
        return orderService.cancel(id);
    }

    private LocalDate parseDate(Object value) {
        if (value == null) {
            return null;
        }
        String s = value.toString().trim();
        if (s.isEmpty()) {
            return null;
        }
        return LocalDate.parse(s.substring(0, 10));
    }
}
