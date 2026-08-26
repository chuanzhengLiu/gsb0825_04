package com.innflow.repository;

import com.innflow.entity.ChecklistTemplate;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ChecklistTemplateRepository extends JpaRepository<ChecklistTemplate, Long> {

    List<ChecklistTemplate> findByActiveTrueOrderBySortOrderAscIdAsc();

    List<ChecklistTemplate> findByActiveTrueAndRoomTypeIdOrderBySortOrderAscIdAsc(Long roomTypeId);

    List<ChecklistTemplate> findByActiveTrueAndRoomTypeIdIsNullOrderBySortOrderAscIdAsc();
}
