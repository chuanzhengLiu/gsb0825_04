package com.innflow.controller;

import com.innflow.dto.Mappers;
import com.innflow.exception.BusinessException;
import com.innflow.exception.NotFoundException;
import com.innflow.model.CleaningTask;
import com.innflow.model.MaintenanceReport;
import com.innflow.model.ReportStatus;
import com.innflow.model.Room;
import com.innflow.repository.CleaningTaskRepository;
import com.innflow.repository.MaintenanceReportRepository;
import com.innflow.repository.RoomRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/reports")
public class ReportController {

    private final MaintenanceReportRepository reportRepository;
    private final RoomRepository roomRepository;
    private final CleaningTaskRepository taskRepository;

    public ReportController(MaintenanceReportRepository reportRepository, RoomRepository roomRepository,
                            CleaningTaskRepository taskRepository) {
        this.reportRepository = reportRepository;
        this.roomRepository = roomRepository;
        this.taskRepository = taskRepository;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public List<Map<String, Object>> list(@RequestParam(required = false) ReportStatus status,
                                          @RequestParam(required = false) Long roomId) {
        Specification<MaintenanceReport> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (roomId != null) {
                predicates.add(cb.equal(root.get("room").get("id"), roomId));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        return reportRepository.findAll(spec).stream()
                .sorted(Comparator.comparing(MaintenanceReport::getId).reversed())
                .map(Mappers::toMap)
                .toList();
    }

    @PostMapping
    @Transactional
    public Map<String, Object> create(@RequestBody Map<String, Object> body) {
        Long roomId = body.get("roomId") == null ? null : Long.valueOf(body.get("roomId").toString());
        if (roomId == null) {
            throw new BusinessException("房间不能为空");
        }
        Room room = roomRepository.findById(roomId)
                .orElseThrow(() -> new NotFoundException("房间不存在"));
        String reporterName = body.get("reporterName") == null ? null : body.get("reporterName").toString();
        String description = body.get("description") == null ? null : body.get("description").toString();
        if (reporterName == null || reporterName.isBlank()) {
            throw new BusinessException("上报人不能为空");
        }
        if (description == null || description.isBlank()) {
            throw new BusinessException("异常描述不能为空");
        }
        MaintenanceReport report = new MaintenanceReport();
        report.setRoom(room);
        report.setReporterName(reporterName);
        report.setDescription(description);
        report.setPhotoUrl(body.get("photoUrl") == null ? null : body.get("photoUrl").toString());
        if (body.get("taskId") != null) {
            CleaningTask task = taskRepository.findById(Long.valueOf(body.get("taskId").toString()))
                    .orElseThrow(() -> new NotFoundException("清洁任务不存在"));
            report.setTask(task);
        }
        return Mappers.toMap(reportRepository.save(report));
    }

    @PostMapping("/{id}/start")
    @Transactional
    public Map<String, Object> start(@PathVariable Long id) {
        MaintenanceReport report = reportRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("异常上报不存在"));
        if (report.getStatus() == ReportStatus.RESOLVED) {
            throw new BusinessException("已解决的上报不可再处理");
        }
        report.setStatus(ReportStatus.IN_PROGRESS);
        return Mappers.toMap(reportRepository.save(report));
    }

    @PostMapping("/{id}/resolve")
    @Transactional
    public Map<String, Object> resolve(@PathVariable Long id) {
        MaintenanceReport report = reportRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("异常上报不存在"));
        report.setStatus(ReportStatus.RESOLVED);
        return Mappers.toMap(reportRepository.save(report));
    }
}
