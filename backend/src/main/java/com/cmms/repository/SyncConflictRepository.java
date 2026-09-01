package com.cmms.repository;

import com.cmms.entity.SyncConflict;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SyncConflictRepository extends JpaRepository<SyncConflict, Long> {
    List<SyncConflict> findByWorkOrderId(Long workOrderId);
}
