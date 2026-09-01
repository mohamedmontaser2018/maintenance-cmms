package com.cmms.entity;

import jakarta.persistence.Column;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

/**
 * Common columns every business table carries: id, created_at, created_by,
 * updated_at, updated_by, status, version (optimistic locking).
 *
 * No default initializer on `version` (not "= 0L"): Spring Data JPA's default
 * isNew() check for an entity with a @Version field is "new if version is
 * null". Eagerly initializing it makes every brand-new entity look
 * pre-existing, which routes save() through entityManager.merge() instead of
 * persist() - merge() returns a DIFFERENT managed copy, so the id generated
 * by the INSERT never gets written back onto the original object.
 */
@Getter
@Setter
@MappedSuperclass
@EntityListeners(AuditingEntityListener.class)
public abstract class BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    @Column(nullable = false)
    private Long version;

    // LocalDateTime, not OffsetDateTime: Spring Data's auditing DateTimeProvider
    // only converts "now" into a fixed set of temporal types - OffsetDateTime
    // isn't one of them. hibernate.jdbc.time_zone=UTC keeps this consistently
    // interpreted as UTC against the TIMESTAMPTZ columns.
    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @CreatedBy
    @Column(name = "created_by", updatable = false, length = 100)
    private String createdBy;

    @LastModifiedDate
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @LastModifiedBy
    @Column(name = "updated_by", length = 100)
    private String updatedBy;

    @Column(nullable = false, length = 30)
    private String status = "ACTIVE";
}
