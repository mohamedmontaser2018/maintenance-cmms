package com.cmms.repository;

import com.cmms.entity.WorkOrderMaterial;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface WorkOrderMaterialRepository extends JpaRepository<WorkOrderMaterial, Long> {
    List<WorkOrderMaterial> findByWorkOrderId(Long workOrderId);

    Optional<WorkOrderMaterial> findByIdempotencyKey(UUID idempotencyKey);
}
