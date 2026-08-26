package com.innflow.controller;

import com.innflow.common.AuthUser;
import com.innflow.entity.ChecklistTemplate;
import com.innflow.service.ChecklistService;
import com.innflow.service.CleaningService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
public class ChecklistController {

    private final ChecklistService checklistService;
    private final CleaningService cleaningService;

    public ChecklistController(ChecklistService checklistService, CleaningService cleaningService) {
        this.checklistService = checklistService;
        this.cleaningService = cleaningService;
    }

    @GetMapping("/api/checklist-templates")
    public List<ChecklistTemplate> templates() {
        return checklistService.listTemplates();
    }

    @PostMapping("/api/checklist-templates")
    public ChecklistTemplate createTemplate(@RequestBody ChecklistTemplate template,
                                            HttpServletRequest request) {
        CurrentUserUtil.requireManager(request);
        template.setId(null);
        return checklistService.saveTemplate(template);
    }

    @PutMapping("/api/checklist-templates/{id}")
    public ChecklistTemplate updateTemplate(@PathVariable Long id, @RequestBody ChecklistTemplate template,
                                            HttpServletRequest request) {
        CurrentUserUtil.requireManager(request);
        template.setId(id);
        return checklistService.saveTemplate(template);
    }

    @DeleteMapping("/api/checklist-templates/{id}")
    public Map<String, Object> deleteTemplate(@PathVariable Long id, HttpServletRequest request) {
        CurrentUserUtil.requireManager(request);
        checklistService.deleteTemplate(id);
        return Map.of("success", true);
    }

    /** 保洁员手机端勾选/取消检查项 */
    @PatchMapping("/api/checklist-items/{id}")
    public Object toggleItem(@PathVariable Long id, @RequestBody Map<String, Object> body,
                             HttpServletRequest request) {
        AuthUser actor = CurrentUserUtil.current(request);
        boolean checked = Boolean.parseBoolean(String.valueOf(body.getOrDefault("checked", true)));
        String remark = body.get("remark") == null ? null : body.get("remark").toString();
        return cleaningService.toggleItem(id, checked, remark, actor);
    }
}
