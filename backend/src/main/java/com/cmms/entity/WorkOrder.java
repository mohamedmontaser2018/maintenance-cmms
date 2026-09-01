package com.cmms.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * status lifecycle: OPEN -&gt; ASSIGNED -&gt; IN_PROGRESS -&gt; COMPLETED
 *                                              \-&gt; ON_HOLD -&gt; IN_PROGRESS
 *                    OPEN/ASSIGNED -&gt; CANCELLED
 * <p>
 * `status`, `priority`, `assignedTo`, and `scheduledDate` are the fields a web
 * dispatcher and an offline mobile technician can both independently change.
 * See SyncService for the field-level last-write-wins conflict policy that
 * governs this table.
 */
@Entity
@Table(name = "work_orders")
@Getter
@Setter
@NoArgsConstructor
public class WorkOrder extends BaseEntity {

    @Column(name = "wo_number", nullable = false, unique = true, length = 50)
    private String woNumber;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "work_request_id")
    private WorkRequest workRequest;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "schedule_id")
    private MaintenanceSchedule schedule;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "asset_id", nullable = false)
    private Asset asset;

    @Column(nullable = false, length = 20)
    private String type = "CORRECTIVE";

    @Column(nullable = false, length = 20)
    private String priority = "MEDIUM";

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assigned_to")
    private User assignedTo;

    @Column(name = "scheduled_date")
    private LocalDate scheduledDate;

    @Column(name = "due_date")
    private LocalDate dueDate;

    @Column(length = 2000)
    private String description;

    @Column(name = "completion_notes", length = 2000)
    private String completionNotes;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;
}
