package com.innflow.repository;

import com.innflow.model.Cleaner;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CleanerRepository extends JpaRepository<Cleaner, Long> {

    List<Cleaner> findByActiveTrueOrderByIdAsc();
}
