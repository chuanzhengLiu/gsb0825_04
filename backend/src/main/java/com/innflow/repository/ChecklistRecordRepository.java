package com.innflow.repository;

import com.innflow.model.ChecklistRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ChecklistRecordRepository extends JpaRepository<ChecklistRecord, Long> {

    List<ChecklistRecord> findByTaskIdOrderByItemSortOrderAscIdAsc(Long taskId);

    Optional<ChecklistRecord> findByIdAndTaskId(Long id, Long taskId);
}
