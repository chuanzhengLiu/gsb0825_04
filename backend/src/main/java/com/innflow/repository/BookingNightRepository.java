package com.innflow.repository;

import com.innflow.entity.BookingNight;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface BookingNightRepository extends JpaRepository<BookingNight, Long> {

    List<BookingNight> findByBookingId(Long bookingId);

    void deleteByBookingId(Long bookingId);
}
