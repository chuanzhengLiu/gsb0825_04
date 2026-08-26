package com.innflow.repository;

import com.innflow.model.MaintenanceReport;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface MaintenanceReportRepository extends JpaRepository<MaintenanceReport, Long>, JpaSpecificationExecutor<MaintenanceReport> {
}
