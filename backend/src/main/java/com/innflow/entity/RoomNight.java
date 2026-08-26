package com.innflow.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

/**
 * 房晚占用行：一间房一个自然夜最多只能有一条记录。
 * ORDER：订单夜区间 [checkInDate, checkOutDate) 的每一夜；
 * MAINTENANCE：封房维护闭区间 [startDate, endDate] 的每一夜。
 * 数据库唯一约束 uk_room_night 是防止并发超卖/重复封房的最终硬保证：
 * 两个渠道同时录入同房同夜时，只有一个事务能插入成功，另一个触发唯一键冲突并整体回滚。
 */
@Entity
@Table(name = "room_night",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_room_night",
                columnNames = {"room_id", "night_date"}))
@Getter
@Setter
public class RoomNight {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "room_id", nullable = false)
    private Long roomId;

    @Column(name = "night_date", nullable = false)
    private LocalDate nightDate;

    /** ORDER=订单占用，MAINTENANCE=封房维护占用 */
    @Column(name = "source_type", nullable = false, length = 20)
    private String sourceType;

    /** 关联 orders.id 或 maintenance.id */
    @Column(name = "ref_id", nullable = false)
    private Long refId;
}
