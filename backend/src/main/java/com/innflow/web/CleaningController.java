package com.innflow.web;

import com.innflow.domain.ChecklistItem;
import com.innflow.domain.CleaningStatus;
import com.innflow.domain.CleaningTask;
import com.innflow.service.CleaningService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/cleaning")
public class CleaningController {

    private final CleaningService cleaningService;

    public CleaningController(CleaningService cleaningService) {
        this.cleaningService = cleaningService;
    }

    /** 清洁排班看板：按日期范围返回任务。 */
    @GetMapping("/tasks")
    public List<CleaningTask> tasks(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return cleaningService.findByDateRange(from, to);
    }

    @GetMapping("/tasks/{id}")
    public CleaningTask task(@PathVariable Long id) {
        return cleaningService.get(id);
    }

    /** 拖拽改派保洁员。 */
    @PatchMapping("/tasks/{id}/assign")
    public CleaningTask assign(@PathVariable Long id, @RequestBody Map<String, Long> body) {
        return cleaningService.reassign(id, body.get("cleanerId"));
    }

    @PatchMapping("/tasks/{id}/status")
    public CleaningTask status(@PathVariable Long id, @RequestBody Map<String, String> body) {
        return cleaningService.updateStatus(id, CleaningStatus.valueOf(body.get("status")));
    }

    @GetMapping("/tasks/{id}/checklist")
    public List<ChecklistItem> checklist(@PathVariable Long id) {
        return cleaningService.getChecklist(id);
    }

    /** 保洁员手机勾选检查项。 */
    @PatchMapping("/checklist/{itemId}")
    public ChecklistItem toggle(@PathVariable Long itemId, @RequestBody Map<String, Boolean> body) {
        return cleaningService.toggleChecklistItem(itemId, Boolean.TRUE.equals(body.get("checked")));
    }
}
