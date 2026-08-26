package com.innflow.controller;

import com.innflow.common.Result;
import com.innflow.dto.ChecklistResponse;
import com.innflow.service.ChecklistService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/checklists")
@RequiredArgsConstructor
public class ChecklistController {

    private final ChecklistService checklistService;

    @GetMapping("/task/{taskId}")
    public Result<ChecklistResponse> getByTask(@PathVariable Long taskId) {
        return Result.success(checklistService.getByTaskId(taskId));
    }

    @PatchMapping("/items/{itemId}")
    public Result<ChecklistResponse> toggleItem(@PathVariable Long itemId,
                                                @RequestBody Map<String, Boolean> body) {
        Boolean checked = body.get("checked");
        return Result.success(checklistService.toggleItem(itemId, Boolean.TRUE.equals(checked)));
    }
}
