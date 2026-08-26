package com.innflow.repository;

import com.innflow.common.Enums;
import com.innflow.entity.CleaningTask;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface CleaningTaskRepository extends JpaRepository<CleaningTask, Long> {

    Optional<CleaningTask> findByTaskNo(String taskNo);

    List<CleaningTask> findByScheduledDateBetween(LocalDate start, LocalDate end);

    List<CleaningTask> findByCleanerIdAndScheduledDateBetween(Long cleanerId, LocalDate start, LocalDate end);

    List<CleaningTask> findByRoomIdAndScheduledDate(Long roomId, LocalDate scheduledDate);

    @Query("SELECT ct.cleanerId, COUNT(ct) FROM CleaningTask ct WHERE ct.scheduledDate = :date " +
           "AND ct.status IN :statuses AND ct.cleanerId IS NOT NULL GROUP BY ct.cleanerId")
    List<Object[]> countAssignedByCleanerOnDate(@Param("date") LocalDate date,
                                                @Param("statuses") List<Enums.CleaningTaskStatus> statuses);

    @Query("SELECT ct FROM CleaningTask ct WHERE ct.bookingId = :bookingId")
    List<CleaningTask> findByBookingId(@Param("bookingId") Long bookingId);

    List<CleaningTask> findByStatusIn(List<Enums.CleaningTaskStatus> statuses);
}
