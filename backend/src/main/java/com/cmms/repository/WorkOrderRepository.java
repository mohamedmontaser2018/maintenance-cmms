package com.cmms.repository;

import com.cmms.entity.WorkOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.Optional;

public interface WorkOrderRepository extends JpaRepository<WorkOrder, Long>, JpaSpecificationExecutor<WorkOrder> {
    Optional<WorkOrder> findByWoNumber(String woNumber);

    List<WorkOrder> findByAssignedToId(Long userId);

    List<WorkOrder> findByScheduleId(Long scheduleId);

    long countByWoNumberStartingWith(String prefix);
}
