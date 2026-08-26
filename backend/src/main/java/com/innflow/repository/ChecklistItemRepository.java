package com.innflow.repository;

import com.innflow.entity.ChecklistItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ChecklistItemRepository extends JpaRepository<ChecklistItem, Long> {

    List<ChecklistItem> findByTaskIdOrderBySortOrderAscIdAsc(Long taskId);

    long countByTaskIdAndRequiredTrueAndCheckedFalse(Long taskId);

    long countByTaskIdAndCheckedTrue(Long taskId);
}
