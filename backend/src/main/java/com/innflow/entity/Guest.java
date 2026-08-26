package com.innflow.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 入住人登记信息。预留公安旅业系统推送接口（PoliceSyncService）。
 */
@Entity
@Table(name = "guest")
@Getter
@Setter
public class Guest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "order_id", nullable = false)
    private Long orderId;

    @Column(nullable = false, length = 50)
    private String name;

    @Column(length = 20)
    private String phone;

    @Column(name = "id_card", length = 30)
    private String idCard;

    /** M/F */
    @Column(length = 2)
    private String gender;

    @Column(name = "is_primary", nullable = false)
    private Boolean primary = true;

    @Column(name = "check_in_time")
    private LocalDateTime checkInTime;

    @Column(name = "check_out_time")
    private LocalDateTime checkOutTime;

    /** 是否已推送公安旅业系统 */
    @Column(name = "police_synced", nullable = false)
    private Boolean policeSynced = false;

    @Column(name = "police_sync_msg", length = 255)
    private String policeSyncMsg;

    @Column(name = "created_at")
    private LocalDateTime createdAt = LocalDateTime.now();
}
