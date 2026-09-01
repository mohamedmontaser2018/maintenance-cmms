package com.cmms.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "sync_devices")
@Getter
@Setter
@NoArgsConstructor
public class SyncDevice extends BaseEntity {

    @Column(name = "device_id", nullable = false, unique = true, length = 100)
    private String deviceId;

    @ManyToOne
    private User user;

    @Column(length = 255)
    private String label;

    @Column(name = "last_synced_at")
    private LocalDateTime lastSyncedAt;
}
