package com.cmms.repository;

import com.cmms.entity.MaintenanceCost;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MaintenanceCostRepository extends JpaRepository<MaintenanceCost, Long> {
    List<MaintenanceCost> findByWorkOrderId(Long workOrderId);
}
