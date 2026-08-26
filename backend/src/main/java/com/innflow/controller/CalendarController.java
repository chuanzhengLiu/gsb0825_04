package com.innflow.controller;

import com.innflow.service.CalendarService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.Map;

@RestController
@RequestMapping("/api/calendar")
public class CalendarController {

    private final CalendarService calendarService;

    public CalendarController(CalendarService calendarService) {
        this.calendarService = calendarService;
    }

    /**
     * 房态日历：返回 [start, end] 内每间房每天的房态。
     * 默认今天起 14 天。
     */
    @GetMapping
    public Map<String, Object> calendar(@RequestParam(required = false) String start,
                                        @RequestParam(required = false) String end) {
        LocalDate startDate = start == null ? LocalDate.now() : LocalDate.parse(start);
        LocalDate endDate = end == null ? startDate.plusDays(13) : LocalDate.parse(end);
        if (endDate.isBefore(startDate)) {
            endDate = startDate;
        }
        return calendarService.build(startDate, endDate);
    }
}
