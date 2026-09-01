package com.cmms.repository;

import com.cmms.entity.WorkOrderOperation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface WorkOrderOperationRepository extends JpaRepository<WorkOrderOperation, Long> {
    List<WorkOrderOperation> findByWorkOrderIdOrderBySequenceNo(Long workOrderId);
}
