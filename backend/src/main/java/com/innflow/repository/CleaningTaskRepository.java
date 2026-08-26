package com.innflow.repository;

import com.innflow.domain.CleaningStatus;
import com.innflow.domain.CleaningTask;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface CleaningTaskRepository extends JpaRepository<CleaningTask, Long> {
    List<CleaningTask> findByScheduledDate(LocalDate scheduledDate);
    List<CleaningTask> findByScheduledDateBetween(LocalDate from, LocalDate to);
    List<CleaningTask> findByCleanerIdAndScheduledDate(Long cleanerId, LocalDate scheduledDate);
    List<CleaningTask> findByStatus(CleaningStatus status);
    boolean existsByBookingId(Long bookingId);
    List<CleaningTask> findByRoomIdAndScheduledDate(Long roomId, LocalDate scheduledDate);
}
