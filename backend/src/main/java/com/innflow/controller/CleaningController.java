package com.innflow.controller;

import com.innflow.common.AuthUser;
import com.innflow.entity.ChecklistItem;
import com.innflow.entity.CleaningTask;
import com.innflow.service.CleaningService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/cleaning-tasks")
public class CleaningController {

    private final CleaningService cleaningService;

    public CleaningController(CleaningService cleaningService) {
        this.cleaningService = cleaningService;
    }

    @GetMapping
    public List<Map<String, Object>> list(@RequestParam(required = false) String from,
                                          @RequestParam(required = false) String to,
                                          @RequestParam(required = false) Long assigneeId,
                                          @RequestParam(required = false) String status,
                                          HttpServletRequest request) {
        LocalDate today = LocalDate.now();
        LocalDate fromDate = from == null ? today.minusDays(3) : LocalDate.parse(from);
        LocalDate toDate = to == null ? today.plusDays(10) : LocalDate.parse(to);
        AuthUser actor = CurrentUserUtil.current(request);
        return cleaningService.listTasks(fromDate, toDate, assigneeId, status, actor);
    }

    @GetMapping("/{id}")
    public Map<String, Object> detail(@PathVariable Long id) {
        return cleaningService.taskDetail(id);
    }

    @GetMapping("/{id}/checklist")
    public List<ChecklistItem> checklist(@PathVariable Long id) {
        return cleaningService.getChecklist(id);
    }

    /** 店长手动新建清洁任务（计划清洁/返工） */
    @PostMapping
    public Object create(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        CurrentUserUtil.requireManager(request);
        Long roomId = Long.valueOf(body.get("roomId").toString());
        LocalDate taskDate = LocalDate.parse(body.get("taskDate").toString().substring(0, 10));
        Long assigneeId = body.get("assigneeId") == null || body.get("assigneeId").toString().isBlank()
                ? null : Long.valueOf(body.get("assigneeId").toString());
        Integer priority = body.get("priority") == null ? 0 : Integer.valueOf(body.get("priority").toString());
        String remark = (String) body.get("remark");
        return cleaningService.createManual(roomId, taskDate, assigneeId, priority, remark);
    }

    /** 拖拽排班：调整任务日期和/或负责人 */
    @PatchMapping("/{id}/schedule")
    public Object reschedule(@PathVariable Long id, @RequestBody Map<String, Object> body,
                             HttpServletRequest request) {
        AuthUser manager = CurrentUserUtil.requireManager(request);
        LocalDate newDate = body.get("taskDate") == null ? null
                : LocalDate.parse(body.get("taskDate").toString().substring(0, 10));
        Long assigneeId = null;
        if (body.containsKey("assigneeId") && body.get("assigneeId") != null
                && !body.get("assigneeId").toString().isBlank()) {
            assigneeId = Long.valueOf(body.get("assigneeId").toString());
        }
        return cleaningService.reschedule(id, newDate, assigneeId, manager);
    }

    /** 状态流转：开始清洁/完成清洁/店长检查确认/取消 */
    @PostMapping("/{id}/status")
    public Object changeStatus(@PathVariable Long id, @RequestBody Map<String, String> body,
                               HttpServletRequest request) {
        AuthUser actor = CurrentUserUtil.current(request);
        return cleaningService.changeStatus(id, body.get("status"), actor);
    }

    /** 一键自动派单 */
    @PostMapping("/auto-assign")
    public Map<String, Object> autoAssign(@RequestParam(required = false) String date,
                                          HttpServletRequest request) {
        CurrentUserUtil.requireManager(request);
        LocalDate until = date == null ? LocalDate.now() : LocalDate.parse(date);
        int count = cleaningService.autoAssignPending(until);
        return Map.of("assigned", count);
    }
}
