package com.innflow.repository;

import com.innflow.entity.ExceptionReport;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ExceptionReportRepository extends JpaRepository<ExceptionReport, Long> {

    List<ExceptionReport> findAllByOrderByCreatedAtDesc();

    List<ExceptionReport> findByStatusOrderByCreatedAtDesc(String status);

    long countByStatusNot(String status);
}
