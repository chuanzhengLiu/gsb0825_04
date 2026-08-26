package com.innflow.service;

import com.innflow.common.ApiException;
import com.innflow.entity.ExceptionPhoto;
import com.innflow.entity.ExceptionReport;
import com.innflow.entity.Room;
import com.innflow.entity.SysUser;
import com.innflow.repository.ExceptionPhotoRepository;
import com.innflow.repository.ExceptionReportRepository;
import com.innflow.repository.SysUserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class ExceptionService {

    private static final DateTimeFormatter NO_FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final ExceptionReportRepository reportRepository;
    private final ExceptionPhotoRepository photoRepository;
    private final SysUserRepository userRepository;
    private final RoomService roomService;

    public ExceptionService(ExceptionReportRepository reportRepository,
                            ExceptionPhotoRepository photoRepository,
                            SysUserRepository userRepository,
                            RoomService roomService) {
        this.reportRepository = reportRepository;
        this.photoRepository = photoRepository;
        this.userRepository = userRepository;
        this.roomService = roomService;
    }

    /**
     * 上报房务异常（设施损坏等），状态 OPEN 即视为已通知维修。
     */
    @Transactional
    public ExceptionReport report(Long roomId, Long reporterId, Long taskId, String title,
                                  String description, String severity, List<String> photoUrls) {
        Room room = roomService.getRoom(roomId);
        if (description == null || description.isBlank()) {
            throw ApiException.badRequest("请填写异常描述");
        }
        ExceptionReport report = new ExceptionReport();
        report.setReportNo("EX" + LocalDateTime.now().format(NO_FMT)
                + String.format("%03d", ThreadLocalRandom.current().nextInt(1000)));
        report.setRoomId(room.getId());
        report.setReporterId(reporterId);
        report.setTaskId(taskId);
        report.setTitle(title);
        report.setDescription(description);
        report.setSeverity(severity == null ? "MEDIUM" : severity);
        report.setStatus("OPEN");
        report = reportRepository.save(report);
        if (photoUrls != null) {
            for (String url : photoUrls) {
                ExceptionPhoto photo = new ExceptionPhoto();
                photo.setExceptionId(report.getId());
                photo.setUrl(url);
                photoRepository.save(photo);
            }
        }
        return report;
    }

    @Transactional
    public ExceptionReport updateStatus(Long id, String status, String resolutionRemark) {
        ExceptionReport report = reportRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("异常上报不存在"));
        if (!List.of("OPEN", "REPAIRING", "RESOLVED").contains(status)) {
            throw ApiException.badRequest("无效的状态");
        }
        report.setStatus(status);
        if (resolutionRemark != null) {
            report.setResolutionRemark(resolutionRemark);
        }
        if ("RESOLVED".equals(status)) {
            report.setResolvedAt(LocalDateTime.now());
        }
        return reportRepository.save(report);
    }

    /** 列表（含房间、上报人、照片），可按状态过滤 */
    public List<Map<String, Object>> list(String status) {
        List<ExceptionReport> reports = status == null || status.isBlank()
                ? reportRepository.findAllByOrderByCreatedAtDesc()
                : reportRepository.findByStatusOrderByCreatedAtDesc(status);
        Map<Long, Room> rooms = roomService.roomMap();
        Map<Long, SysUser> users = new HashMap<>();
        userRepository.findAll().forEach(u -> users.put(u.getId(), u));
        List<Map<String, Object>> result = new ArrayList<>();
        for (ExceptionReport r : reports) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", r.getId());
            m.put("reportNo", r.getReportNo());
            m.put("roomId", r.getRoomId());
            m.put("reporterId", r.getReporterId());
            m.put("taskId", r.getTaskId());
            m.put("title", r.getTitle());
            m.put("description", r.getDescription());
            m.put("severity", r.getSeverity());
            m.put("status", r.getStatus());
            m.put("resolutionRemark", r.getResolutionRemark());
            m.put("resolvedAt", r.getResolvedAt());
            m.put("createdAt", r.getCreatedAt());
            Room room = rooms.get(r.getRoomId());
            m.put("roomNo", room == null ? "" : room.getRoomNo());
            SysUser reporter = users.get(r.getReporterId());
            m.put("reporterName", reporter == null ? "" : reporter.getRealName());
            m.put("photos", photoRepository.findByExceptionIdOrderByIdAsc(r.getId())
                    .stream().map(ExceptionPhoto::getUrl).toList());
            result.add(m);
        }
        return result;
    }

    public long openCount() {
        return reportRepository.countByStatusNot("RESOLVED");
    }
}
