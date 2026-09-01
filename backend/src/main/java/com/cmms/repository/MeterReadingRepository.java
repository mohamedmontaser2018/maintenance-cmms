package com.cmms.repository;

import com.cmms.entity.MeterReading;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MeterReadingRepository extends JpaRepository<MeterReading, Long> {
    List<MeterReading> findByAssetMeterIdOrderByReadingDateDesc(Long assetMeterId);

    Optional<MeterReading> findByIdempotencyKey(UUID idempotencyKey);
}
