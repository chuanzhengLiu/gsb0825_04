package com.innflow.repository;

import com.innflow.entity.CleaningTask;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface CleaningTaskRepository extends JpaRepository<CleaningTask, Long> {

    List<CleaningTask> findByTaskDateBetweenOrderByTaskDateAscPriorityDescIdAsc(LocalDate from, LocalDate to);

    List<CleaningTask> findByAssigneeIdAndTaskDateBetweenOrderByTaskDateAscIdAsc(Long assigneeId, LocalDate from, LocalDate to);

    List<CleaningTask> findByOrderIdAndStatusNotOrderByTaskDateAsc(Long orderId, String status);

    List<CleaningTask> findByTaskDateAndStatusNotOrderByPriorityDescIdAsc(LocalDate date, String status);

    /** 统计某保洁员某天的有效任务数（自动分配负载均衡用） */
    long countByAssigneeIdAndTaskDateAndStatusNot(Long assigneeId, LocalDate taskDate, String status);

    /** 统计某保洁员未完成任务总数（负载均衡平局决胜用） */
    long countByAssigneeIdAndStatusIn(Long assigneeId, List<String> statuses);

    @Query("select t from CleaningTask t where t.status in ('PENDING','ASSIGNED','IN_PROGRESS') " +
            "and t.taskDate <= :date order by t.taskDate asc, t.priority desc")
    List<CleaningTask> findOpenTasksUntil(@Param("date") LocalDate date);

    long countByStatusIn(List<String> statuses);
}
