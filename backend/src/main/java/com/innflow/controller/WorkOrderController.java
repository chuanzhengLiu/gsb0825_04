package com.innflow.controller;

import com.innflow.common.Enums;
import com.innflow.common.Result;
import com.innflow.dto.WorkOrderRequest;
import com.innflow.entity.WorkOrder;
import com.innflow.service.WorkOrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/work-orders")
@RequiredArgsConstructor
public class WorkOrderController {

    private final WorkOrderService workOrderService;

    @GetMapping
    public Result<List<WorkOrder>> list(@RequestParam(required = false) String status) {
        return Result.success(workOrderService.findAll(status));
    }

    @GetMapping("/{id}")
    public Result<WorkOrder> get(@PathVariable Long id) {
        return Result.success(workOrderService.findById(id));
    }

    @GetMapping("/by-exception/{exceptionId}")
    public Result<WorkOrder> byException(@PathVariable Long exceptionId) {
        return Result.success(workOrderService.findByExceptionId(exceptionId));
    }

    @PostMapping
    public Result<WorkOrder> create(@Valid @RequestBody WorkOrderRequest req) {
        return Result.success(workOrderService.create(req));
    }

    @PutMapping("/{id}")
    public Result<WorkOrder> update(@PathVariable Long id, @Valid @RequestBody WorkOrderRequest req) {
        return Result.success(workOrderService.update(id, req));
    }

    @PatchMapping("/{id}/assign")
    public Result<WorkOrder> assign(@PathVariable Long id, @RequestBody Map<String, String> body) {
        String assignee = body.get("assignee");
        String contact = body.get("contact");
        return Result.success(workOrderService.assign(id, assignee, contact));
    }

    @PatchMapping("/{id}/status")
    public Result<WorkOrder> updateStatus(@PathVariable Long id,
                                          @RequestParam Enums.WorkOrderStatus status,
                                          @RequestParam(required = false) String resolution) {
        return Result.success(workOrderService.updateStatus(id, status, resolution));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        workOrderService.delete(id);
        return Result.success();
    }
}
