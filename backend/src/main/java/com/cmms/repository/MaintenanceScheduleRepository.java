package com.cmms.repository;

import com.cmms.entity.MaintenanceSchedule;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface MaintenanceScheduleRepository extends JpaRepository<MaintenanceSchedule, Long> {

    List<MaintenanceSchedule> findByMeterId(Long meterId);

    /**
     * ID-only projection, deliberately NOT the full entity: MeterReadingService
     * iterates these ids and then re-fetches each one with
     * {@link #findByIdForUpdate}. If it instead iterated full entities loaded
     * here, Hibernate would already hold that row in this transaction's
     * first-level cache at whatever version it had BEFORE the lock - and if a
     * concurrent transaction commits a version bump in between, the later
     * locked re-read collides with the stale cached version and Hibernate
     * throws StaleObjectStateException, even though re-reading fresher state
     * under lock is exactly the intended behavior here.
     */
    @Query("select s.id from MaintenanceSchedule s where s.meter.id = :meterId")
    List<Long> findIdsByMeterId(Long meterId);

    /**
     * Row-level lock used by MeterReadingService.recordReading() to make
     * threshold-crossing detection concurrency-safe: two near-simultaneous
     * readings against the same schedule serialize on this row. The first
     * transaction to acquire the lock reads the current
     * last_triggered_at_reading baseline, decides whether ITS reading
     * crosses the threshold, and (if so) advances the baseline before
     * releasing the lock - so the second transaction, once unblocked, makes
     * its own crossing decision against the now-advanced baseline instead of
     * the stale one. That is what guarantees at most one work order is
     * created per crossing.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from MaintenanceSchedule s where s.id = :id")
    Optional<MaintenanceSchedule> findByIdForUpdate(Long id);
}
