package com.cmms.repository;

import com.cmms.entity.SyncAppliedChange;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface SyncAppliedChangeRepository extends JpaRepository<SyncAppliedChange, Long> {
    Optional<SyncAppliedChange> findByIdempotencyKey(UUID idempotencyKey);

    boolean existsByIdempotencyKey(UUID idempotencyKey);
}
