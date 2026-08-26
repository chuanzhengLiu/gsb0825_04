package com.innflow.service;

import com.innflow.domain.IssueReport;
import com.innflow.domain.IssueStatus;
import com.innflow.repository.IssueReportRepository;
import com.innflow.repository.RoomRepository;
import com.innflow.web.NotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * 房务异常上报服务。保洁员拍照上报设施损坏，系统记录并“通知维修”。
 * 通知维修此处以状态流转 + 日志方式实现（未接入具体通知渠道）。
 */
@Service
public class IssueService {

    private static final Logger log = LoggerFactory.getLogger(IssueService.class);

    private final IssueReportRepository issueRepository;
    private final RoomRepository roomRepository;
    private final String uploadDir;

    public IssueService(IssueReportRepository issueRepository,
                        RoomRepository roomRepository,
                        @Value("${innflow.storage.upload-dir:./uploads}") String uploadDir) {
        this.issueRepository = issueRepository;
        this.roomRepository = roomRepository;
        this.uploadDir = uploadDir;
    }

    @Transactional
    public IssueReport report(Long roomId, String reporter, String description, MultipartFile photo) {
        if (!roomRepository.existsById(roomId)) {
            throw new NotFoundException("房间不存在: id=" + roomId);
        }
        IssueReport issue = new IssueReport();
        issue.setRoomId(roomId);
        issue.setReporter(reporter);
        issue.setDescription(description);
        issue.setStatus(IssueStatus.OPEN);
        if (photo != null && !photo.isEmpty()) {
            issue.setPhotoPath(storePhoto(photo));
        }
        IssueReport saved = issueRepository.save(issue);
        // 通知维修（占位）：仅记录事件，不输出敏感信息
        log.info("房务异常已上报并通知维修: issueId={}, roomId={}", saved.getId(), roomId);
        saved.setStatus(IssueStatus.NOTIFIED);
        return issueRepository.save(saved);
    }

    private String storePhoto(MultipartFile photo) {
        try {
            Path dir = Paths.get(uploadDir);
            Files.createDirectories(dir);
            String original = photo.getOriginalFilename();
            String ext = "";
            if (original != null && original.contains(".")) {
                ext = original.substring(original.lastIndexOf('.'));
            }
            String filename = UUID.randomUUID() + ext;
            Path target = dir.resolve(filename);
            photo.transferTo(target.toAbsolutePath());
            return filename;
        } catch (IOException e) {
            // 不记录文件内容，仅报告失败原因
            throw new IllegalStateException("照片保存失败: " + e.getMessage(), e);
        }
    }

    @Transactional(readOnly = true)
    public List<IssueReport> findAll() {
        return issueRepository.findAll();
    }

    @Transactional
    public IssueReport resolve(Long id) {
        IssueReport issue = issueRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("异常上报不存在: id=" + id));
        issue.setStatus(IssueStatus.RESOLVED);
        issue.setResolvedAt(LocalDateTime.now());
        return issueRepository.save(issue);
    }
}
