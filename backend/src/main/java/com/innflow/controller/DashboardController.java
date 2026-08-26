package com.innflow.controller;

import com.innflow.common.Result;
import com.innflow.dto.DashboardStats;
import com.innflow.service.DashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;

    @GetMapping("/stats")
    public Result<DashboardStats> stats() {
        return Result.success(dashboardService.getStats());
    }
}
