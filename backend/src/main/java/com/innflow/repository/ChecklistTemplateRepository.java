package com.innflow.repository;

import com.innflow.entity.ChecklistTemplate;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface ChecklistTemplateRepository extends JpaRepository<ChecklistTemplate, Long> {
    List<ChecklistTemplate> findByRoomTypeId(Long roomTypeId);
    List<ChecklistTemplate> findByRoomTypeIdIsNull();
}
