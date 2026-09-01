package com.cmms.repository;

import com.cmms.entity.WorkOrderResource;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface WorkOrderResourceRepository extends JpaRepository<WorkOrderResource, Long> {
    List<WorkOrderResource> findByWorkOrderId(Long workOrderId);

    Optional<WorkOrderResource> findByIdempotencyKey(UUID idempotencyKey);
}
