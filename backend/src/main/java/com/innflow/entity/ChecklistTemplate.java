package com.innflow.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

/**
 * 清洁检查项模板。roomTypeId 为空表示所有房型通用的固定检查项。
 */
@Entity
@Table(name = "checklist_template")
@Getter
@Setter
public class ChecklistTemplate {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(name = "room_type_id")
    private Long roomTypeId;

    @Column(name = "sort_order")
    private Integer sortOrder = 0;

    /** 必检项：未勾选不允许完成清洁任务 */
    @Column(nullable = false)
    private Boolean required = true;

    @Column(nullable = false)
    private Boolean active = true;
}
