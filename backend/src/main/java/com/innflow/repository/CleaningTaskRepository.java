package com.innflow.repository;

import com.innflow.model.CleaningTask;
import com.innflow.model.TaskStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.time.LocalDate;
import java.util.List;

public interface CleaningTaskRepository extends JpaRepository<CleaningTask, Long>, JpaSpecificationExecutor<CleaningTask> {

    List<CleaningTask> findByTaskDate(LocalDate taskDate);

    List<CleaningTask> findByRoomIdAndTaskDateAndStatusNot(Long roomId, LocalDate taskDate, TaskStatus status);

    List<CleaningTask> findByRoomIdAndTaskDateBetweenAndStatusNot(Long roomId, LocalDate start, LocalDate end, TaskStatus status);

    long countByCleanerIdAndTaskDate(Long cleanerId, LocalDate taskDate);
}
