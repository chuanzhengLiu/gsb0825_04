package com.innflow.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 清洁任务。订单退房时自动生成（taskDate=退房日期），并按保洁员当日工作量自动分配。
 * 状态：PENDING(待分配) / ASSIGNED(待清洁) / IN_PROGRESS(清洁中) / DONE(已完成) / INSPECTED(已检查) / CANCELLED(已取消)
 */
@Entity
@Table(name = "cleaning_task",
        uniqueConstraints = @UniqueConstraint(name = "uk_task_no", columnNames = "task_no"))
@Getter
@Setter
public class CleaningTask {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "task_no", nullable = false, length = 40)
    private String taskNo;

    @Column(name = "room_id", nullable = false)
    private Long roomId;

    /** 关联订单（退客房清洁）；计划清洁/返工可为空 */
    @Column(name = "order_id")
    private Long orderId;

    @Column(name = "task_date", nullable = false)
    private LocalDate taskDate;

    @Column(name = "assignee_id")
    private Long assigneeId;

    @Column(nullable = false, length = 20)
    private String status = "PENDING";

    /** 0=普通 1=优先（VIP/加急） */
    private Integer priority = 0;

    @Column(length = 255)
    private String remark;

    @Column(name = "finished_at")
    private LocalDateTime finishedAt;

    @Column(name = "created_at")
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "updated_at")
    private LocalDateTime updatedAt = LocalDateTime.now();
}
