package com.innflow.repository;

import com.innflow.entity.CleaningChecklistItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface CleaningChecklistItemRepository extends JpaRepository<CleaningChecklistItem, Long> {
    List<CleaningChecklistItem> findByChecklistIdOrderBySortOrderAsc(Long checklistId);
}
