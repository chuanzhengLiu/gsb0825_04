package com.innflow.repository;

import com.innflow.model.BookingNight;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BookingNightRepository extends JpaRepository<BookingNight, Long> {

    void deleteByBookingId(Long bookingId);

    long countByBookingId(Long bookingId);
}
