package com.cmms.repository;

import com.cmms.entity.AssetMeter;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface AssetMeterRepository extends JpaRepository<AssetMeter, Long> {
    List<AssetMeter> findByAssetId(Long assetId);

    /**
     * Row-level lock so two near-simultaneous readings against the SAME
     * meter serialize their read-modify-write of current_reading, the same
     * way MaintenanceScheduleRepository#findByIdForUpdate serializes
     * threshold-crossing evaluation. Without this, two concurrent
     * transactions both load the meter at the same @Version, both try to
     * bump current_reading, and the second one's UPDATE ... WHERE version=?
     * matches zero rows (Hibernate's optimistic lock), aborting that
     * technician's whole reading instead of just serializing behind the
     * first.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select m from AssetMeter m where m.id = :id")
    Optional<AssetMeter> findByIdForUpdate(Long id);
}
