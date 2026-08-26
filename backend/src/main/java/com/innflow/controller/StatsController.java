package com.innflow.controller;

import com.innflow.service.StatsService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/stats")
public class StatsController {

    private final StatsService statsService;

    public StatsController(StatsService statsService) {
        this.statsService = statsService;
    }

    @GetMapping("/summary")
    public Map<String, Object> summary(@RequestParam String month) {
        return statsService.summary(month);
    }

    @GetMapping("/by-channel")
    public List<Map<String, Object>> byChannel(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate start,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate end) {
        return statsService.byChannel(start, end);
    }

    @GetMapping("/by-room-type")
    public List<Map<String, Object>> byRoomType(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate start,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate end) {
        return statsService.byRoomType(start, end);
    }

    @GetMapping("/by-month")
    public List<Map<String, Object>> byMonth(@RequestParam int year) {
        return statsService.byMonth(year);
    }
}
