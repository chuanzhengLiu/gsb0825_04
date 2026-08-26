package com.innflow.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "cleaning_checklist_item")
public class CleaningChecklistItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "checklist_id", nullable = false)
    private Long checklistId;

    @Column(name = "item_id")
    private Long itemId;

    @Column(nullable = false, length = 255)
    private String content;

    @Column(nullable = false)
    private Boolean checked = false;

    @Column(name = "checked_at")
    private LocalDateTime checkedAt;

    @Column(name = "sort_order", nullable = false)
    private Integer sortOrder = 0;
}
