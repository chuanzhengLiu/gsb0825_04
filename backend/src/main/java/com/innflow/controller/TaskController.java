package com.innflow.controller;

import com.innflow.model.TaskStatus;
import com.innflow.service.TaskService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/tasks")
public class TaskController {

    private final TaskService taskService;

    public TaskController(TaskService taskService) {
        this.taskService = taskService;
    }

    @GetMapping
    public List<Map<String, Object>> list(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) Long cleanerId,
            @RequestParam(required = false) TaskStatus status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate start,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate end) {
        return taskService.list(date, cleanerId, status, start, end);
    }

    @PostMapping
    public Map<String, Object> create(@RequestBody Map<String, Object> body) {
        Long roomId = toLong(body.get("roomId"));
        Long bookingId = toLong(body.get("bookingId"));
        LocalDate taskDate = body.get("taskDate") == null ? null : LocalDate.parse(body.get("taskDate").toString());
        String note = body.get("note") == null ? null : body.get("note").toString();
        return taskService.create(roomId, bookingId, taskDate, note);
    }

    @PostMapping("/{id}/assign")
    public Map<String, Object> assign(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        return taskService.assign(id, toLong(body.get("cleanerId")));
    }

    @PostMapping("/{id}/start")
    public Map<String, Object> start(@PathVariable Long id) {
        return taskService.start(id);
    }

    @PostMapping("/{id}/complete")
    public Map<String, Object> complete(@PathVariable Long id) {
        return taskService.complete(id);
    }

    @PutMapping("/{id}")
    public Map<String, Object> update(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        Long cleanerId = toLong(body.get("cleanerId"));
        LocalDate taskDate = body.get("taskDate") == null ? null : LocalDate.parse(body.get("taskDate").toString());
        String note = body.get("note") == null ? null : body.get("note").toString();
        return taskService.update(id, taskDate, cleanerId, note);
    }

    @GetMapping("/{id}/checklist")
    public List<Map<String, Object>> checklist(@PathVariable Long id) {
        return taskService.records(id);
    }

    @PostMapping("/{id}/checklist/{recordId}/toggle")
    public Map<String, Object> toggle(@PathVariable Long id, @PathVariable Long recordId) {
        return taskService.toggleRecord(id, recordId);
    }

    private Long toLong(Object value) {
        return value == null ? null : Long.valueOf(value.toString());
    }
}
