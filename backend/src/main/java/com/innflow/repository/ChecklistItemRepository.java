package com.innflow.repository;

import com.innflow.model.ChecklistItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ChecklistItemRepository extends JpaRepository<ChecklistItem, Long> {

    List<ChecklistItem> findByRoomIdOrderBySortOrderAscIdAsc(Long roomId);
}
