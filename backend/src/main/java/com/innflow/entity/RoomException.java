package com.innflow.entity;

import com.innflow.common.Enums;
import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "room_exception")
public class RoomException {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "room_id", nullable = false)
    private Long roomId;

    @Column(name = "task_id")
    private Long taskId;

    @Column(name = "cleaner_id")
    private Long cleanerId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private Enums.MaintenanceType type;

    @Column(nullable = false, length = 1000)
    private String description;

    @Column(name = "photo_url", length = 500)
    private String photoUrl;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private Enums.ExceptionStatus status = Enums.ExceptionStatus.REPORTED;

    @Column(length = 1000)
    private String resolution;

    @Column(name = "created_at", insertable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "resolved_at")
    private LocalDateTime resolvedAt;

    @Column(name = "updated_at", insertable = false, updatable = false)
    private LocalDateTime updatedAt;
}
