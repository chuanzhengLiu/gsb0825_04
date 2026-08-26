package com.innflow.repository;

import com.innflow.entity.Guest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface GuestRepository extends JpaRepository<Guest, Long> {

    List<Guest> findByOrderIdOrderByIdAsc(Long orderId);

    List<Guest> findAllByOrderByCreatedAtDesc();
}
