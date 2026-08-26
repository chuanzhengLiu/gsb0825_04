package com.innflow.controller;

import com.innflow.common.Enums;
import com.innflow.common.Result;
import com.innflow.dto.CleaningTaskRequest;
import com.innflow.entity.CleaningTask;
import com.innflow.service.CleaningTaskService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/cleaning/tasks")
@RequiredArgsConstructor
public class CleaningTaskController {

    private final CleaningTaskService taskService;

    @GetMapping
    public Result<List<CleaningTask>> list(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate start,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate end) {
        if (start != null && end != null) {
            return Result.success(taskService.findByDateRange(start, end));
        }
        return Result.success(taskService.findAll());
    }

    @GetMapping("/{id}")
    public Result<CleaningTask> get(@PathVariable Long id) {
        return Result.success(taskService.findById(id));
    }

    @PostMapping
    public Result<CleaningTask> create(@Valid @RequestBody CleaningTaskRequest req) {
        return Result.success(taskService.create(req));
    }

    @PutMapping("/{id}")
    public Result<CleaningTask> update(@PathVariable Long id, @Valid @RequestBody CleaningTaskRequest req) {
        req.setId(id);
        CleaningTask existing = taskService.findById(id);
        existing.setRoomId(req.getRoomId());
        existing.setBookingId(req.getBookingId());
        existing.setCleanerId(req.getCleanerId());
        existing.setScheduledDate(req.getScheduledDate());
        existing.setNotes(req.getNotes());
        if (req.getStatus() != null) {
            existing.setStatus(req.getStatus());
        }
        return Result.success(taskService.assign(id, req.getCleanerId()));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        taskService.delete(id);
        return Result.success();
    }

    @PatchMapping("/{id}/assign")
    public Result<CleaningTask> assign(@PathVariable Long id, @RequestBody Map<String, Long> body) {
        Long cleanerId = body.get("cleanerId");
        return Result.success(taskService.assign(id, cleanerId));
    }

    @PostMapping("/{id}/auto-assign")
    public Result<CleaningTask> autoAssign(@PathVariable Long id) {
        return Result.success(taskService.autoAssign(id));
    }

    @PatchMapping("/{id}/status")
    public Result<CleaningTask> updateStatus(@PathVariable Long id, @RequestParam Enums.CleaningTaskStatus status) {
        return Result.success(taskService.updateStatus(id, status));
    }

    @PatchMapping("/{id}/reschedule")
    public Result<CleaningTask> reschedule(@PathVariable Long id,
                                           @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return Result.success(taskService.reschedule(id, date));
    }
}
