package com.innflow.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 多渠道订单。渠道 channel：MEITUAN(美团)/CTRIP(携程)/TUJIA(途家)/OFFLINE(线下)/DIRECT(直客)。
 * 状态 status：CONFIRMED(已确认/已订) / CHECKED_IN(入住中) / CHECKED_OUT(已退房) / CANCELLED(已取消)。
 * 入住夜区间为半开区间 [checkInDate, checkOutDate)，即退房当天房间不再被夜占。
 */
@Entity
@Table(name = "orders",
        uniqueConstraints = @UniqueConstraint(name = "uk_order_no", columnNames = "order_no"))
@Getter
@Setter
public class BookingOrder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "order_no", nullable = false, length = 40)
    private String orderNo;

    @Column(nullable = false, length = 20)
    private String channel;

    @Column(name = "channel_order_no", length = 64)
    private String channelOrderNo;

    @Column(name = "room_id", nullable = false)
    private Long roomId;

    @Column(name = "guest_name", length = 50)
    private String guestName;

    @Column(name = "guest_phone", length = 20)
    private String guestPhone;

    @Column(name = "check_in_date", nullable = false)
    private LocalDate checkInDate;

    @Column(name = "check_out_date", nullable = false)
    private LocalDate checkOutDate;

    @Column(nullable = false, length = 20)
    private String status = "CONFIRMED";

    @Column(precision = 10, scale = 2)
    private BigDecimal amount;

    @Column(length = 255)
    private String remark;

    @Column(name = "created_by")
    private Long createdBy;

    @Column(name = "created_at")
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "updated_at")
    private LocalDateTime updatedAt = LocalDateTime.now();
}
