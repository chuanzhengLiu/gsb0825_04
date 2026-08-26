package com.innflow.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "booking_night",
        uniqueConstraints = @UniqueConstraint(name = "uk_room_night", columnNames = {"room_id", "night_date"}))
public class BookingNight {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "room_id", nullable = false)
    private Long roomId;

    @Column(name = "night_date", nullable = false)
    private LocalDate nightDate;

    @Column(name = "booking_id", nullable = false)
    private Long bookingId;

    @Column(name = "created_at", insertable = false, updatable = false)
    private LocalDateTime createdAt;

    public BookingNight() {}

    public BookingNight(Long roomId, LocalDate nightDate, Long bookingId) {
        this.roomId = roomId;
        this.nightDate = nightDate;
        this.bookingId = bookingId;
    }
}
