package com.innflow.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "room")
@Getter
@Setter
public class Room {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "room_no", unique = true, nullable = false, length = 20)
    private String roomNo;

    @Column(length = 50)
    private String name;

    @Column(name = "room_type_id", nullable = false)
    private Long roomTypeId;

    private Integer floor;

    /** 可住人数 */
    private Integer capacity;

    @Column(length = 255)
    private String description;

    @Column(nullable = false)
    private Boolean active = true;

    @Column(name = "created_at")
    private LocalDateTime createdAt = LocalDateTime.now();
}
