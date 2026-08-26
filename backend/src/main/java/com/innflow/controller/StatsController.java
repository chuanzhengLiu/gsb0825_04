package com.innflow.controller;

import com.innflow.service.StatsService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.Map;

@RestController
@RequestMapping("/api/stats")
public class StatsController {

    private final StatsService statsService;

    public StatsController(StatsService statsService) {
        this.statsService = statsService;
    }

    @GetMapping("/overview")
    public Map<String, Object> overview(HttpServletRequest request) {
        CurrentUserUtil.requireManager(request);
        return statsService.overview();
    }

    @GetMapping("/revenue")
    public Map<String, Object> revenue(@RequestParam(required = false) String from,
                                       @RequestParam(required = false) String to,
                                       HttpServletRequest request) {
        CurrentUserUtil.requireManager(request);
        LocalDate fromDate = from == null ? null : LocalDate.parse(from);
        LocalDate toDate = to == null ? null : LocalDate.parse(to);
        return statsService.revenue(fromDate, toDate);
    }
}
