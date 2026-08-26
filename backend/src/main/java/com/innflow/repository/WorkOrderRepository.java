package com.innflow.repository;

import com.innflow.common.Enums;
import com.innflow.entity.WorkOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface WorkOrderRepository extends JpaRepository<WorkOrder, Long> {

    List<WorkOrder> findAllByOrderByCreatedAtDesc();

    List<WorkOrder> findByStatusOrderByPriorityDescCreatedAtDesc(Enums.WorkOrderStatus status);

    List<WorkOrder> findByStatusInOrderByPriorityDescCreatedAtDesc(List<Enums.WorkOrderStatus> statuses);

    Optional<WorkOrder> findByExceptionId(Long exceptionId);

    long countByStatus(Enums.WorkOrderStatus status);

    long countByStatusIn(List<Enums.WorkOrderStatus> statuses);
}
