package com.innflow.repository;

import com.innflow.model.Guest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface GuestRepository extends JpaRepository<Guest, Long> {

    List<Guest> findByBookingId(Long bookingId);

    List<Guest> findByNameContaining(String name);
}
