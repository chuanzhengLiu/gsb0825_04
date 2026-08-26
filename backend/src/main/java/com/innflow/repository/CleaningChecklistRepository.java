package com.innflow.repository;

import com.innflow.entity.CleaningChecklist;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface CleaningChecklistRepository extends JpaRepository<CleaningChecklist, Long> {
    Optional<CleaningChecklist> findByTaskId(Long taskId);
}
