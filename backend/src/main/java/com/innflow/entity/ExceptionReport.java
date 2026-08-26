package com.innflow.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 房务异常上报：保洁发现设施损坏等问题时拍照上报，状态 OPEN 即通知维修。
 * 状态：OPEN(待处理) / REPAIRING(维修中) / RESOLVED(已解决)
 */
@Entity
@Table(name = "exception_report",
        uniqueConstraints = @UniqueConstraint(name = "uk_report_no", columnNames = "report_no"))
@Getter
@Setter
public class ExceptionReport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "report_no", nullable = false, length = 40)
    private String reportNo;

    @Column(name = "room_id", nullable = false)
    private Long roomId;

    @Column(name = "reporter_id", nullable = false)
    private Long reporterId;

    @Column(name = "task_id")
    private Long taskId;

    @Column(length = 100)
    private String title;

    @Column(nullable = false, length = 500)
    private String description;

    /** LOW / MEDIUM / HIGH */
    @Column(length = 10)
    private String severity = "MEDIUM";

    @Column(nullable = false, length = 20)
    private String status = "OPEN";

    @Column(name = "resolution_remark", length = 255)
    private String resolutionRemark;

    @Column(name = "resolved_at")
    private LocalDateTime resolvedAt;

    @Column(name = "created_at")
    private LocalDateTime createdAt = LocalDateTime.now();
}
