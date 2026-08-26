package com.innflow.controller;

import com.innflow.common.AuthUser;
import com.innflow.service.ExceptionService;
import com.innflow.service.FileStorageService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/exceptions")
public class ExceptionController {

    private final ExceptionService exceptionService;
    private final FileStorageService fileStorageService;

    public ExceptionController(ExceptionService exceptionService, FileStorageService fileStorageService) {
        this.exceptionService = exceptionService;
        this.fileStorageService = fileStorageService;
    }

    @GetMapping
    public List<Map<String, Object>> list(@RequestParam(required = false) String status) {
        return exceptionService.list(status);
    }

    /**
     * 拍照上报房务异常（multipart/form-data）。
     * 字段：roomId, taskId?, title?, description, severity?, files[]（照片，可直接调用手机相机）
     */
    @PostMapping
    public Object report(@RequestParam Long roomId,
                         @RequestParam(required = false) Long taskId,
                         @RequestParam(required = false) String title,
                         @RequestParam String description,
                         @RequestParam(required = false) String severity,
                         @RequestParam(required = false) MultipartFile[] files,
                         HttpServletRequest request) {
        AuthUser reporter = CurrentUserUtil.current(request);
        List<String> urls = new ArrayList<>();
        if (files != null) {
            for (MultipartFile f : files) {
                if (!f.isEmpty()) {
                    urls.add(fileStorageService.store(f));
                }
            }
        }
        return exceptionService.report(roomId, reporter.id(), taskId, title, description, severity, urls);
    }

    /** 维修处理流转：OPEN -> REPAIRING -> RESOLVED（店长/维修负责人） */
    @PatchMapping("/{id}/status")
    public Object updateStatus(@PathVariable Long id, @RequestBody Map<String, String> body,
                               HttpServletRequest request) {
        CurrentUserUtil.requireManager(request);
        return exceptionService.updateStatus(id, body.get("status"), body.get("resolutionRemark"));
    }
}
