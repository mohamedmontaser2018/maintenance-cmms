package com.cmms.repository;

import com.cmms.entity.SyncDevice;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SyncDeviceRepository extends JpaRepository<SyncDevice, Long> {
    Optional<SyncDevice> findByDeviceId(String deviceId);
}
