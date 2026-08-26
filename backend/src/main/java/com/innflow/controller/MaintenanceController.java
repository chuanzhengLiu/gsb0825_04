package com.innflow.controller;

import com.innflow.common.Result;
import com.innflow.dto.MaintenanceRequest;
import com.innflow.entity.RoomMaintenance;
import com.innflow.service.MaintenanceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/maintenance")
@RequiredArgsConstructor
public class MaintenanceController {

    private final MaintenanceService maintenanceService;

    @GetMapping
    public Result<List<RoomMaintenance>> list(@RequestParam(required = false) Long roomId) {
        if (roomId != null) {
            return Result.success(maintenanceService.findByRoom(roomId));
        }
        return Result.success(maintenanceService.findAll());
    }

    @PostMapping
    public Result<RoomMaintenance> create(@Valid @RequestBody MaintenanceRequest req) {
        return Result.success(maintenanceService.create(req));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        maintenanceService.delete(id);
        return Result.success();
    }
}
