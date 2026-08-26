package com.innflow.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "room")
public class Room {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "room_number", nullable = false, unique = true, length = 32)
    private String roomNumber;

    @Column(nullable = false, length = 64)
    private String name;

    @Column(name = "room_type_id", nullable = false)
    private Long roomTypeId;

    @Column(length = 16)
    private String floor;

    @Column(name = "checklist_template_id")
    private Long checklistTemplateId;

    @Column(nullable = false)
    private Boolean active = true;

    @Column(name = "created_at", insertable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", insertable = false, updatable = false)
    private LocalDateTime updatedAt;
}
