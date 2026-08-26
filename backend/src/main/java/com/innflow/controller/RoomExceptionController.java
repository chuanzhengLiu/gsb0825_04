package com.innflow.controller;

import com.innflow.common.Enums;
import com.innflow.common.Result;
import com.innflow.dto.RoomExceptionRequest;
import com.innflow.entity.RoomException;
import com.innflow.service.RoomExceptionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/exceptions")
@RequiredArgsConstructor
public class RoomExceptionController {

    private final RoomExceptionService exceptionService;

    @GetMapping
    public Result<List<RoomException>> list(@RequestParam(required = false) Long roomId) {
        if (roomId != null) {
            return Result.success(exceptionService.findByRoom(roomId));
        }
        return Result.success(exceptionService.findAll());
    }

    @GetMapping("/{id}")
    public Result<RoomException> get(@PathVariable Long id) {
        return Result.success(exceptionService.findById(id));
    }

    @PostMapping
    public Result<RoomException> create(@Valid @RequestBody RoomExceptionRequest req) {
        return Result.success(exceptionService.create(req));
    }

    @PatchMapping("/{id}/status")
    public Result<RoomException> updateStatus(@PathVariable Long id, @RequestBody Map<String, String> body) {
        Enums.ExceptionStatus status = Enums.ExceptionStatus.valueOf(body.get("status"));
        String resolution = body.get("resolution");
        return Result.success(exceptionService.updateStatus(id, status, resolution));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        exceptionService.delete(id);
        return Result.success();
    }
}
