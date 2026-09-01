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

import java.math.BigDecimal;

@Entity
@Table(name = "work_order_operations")
@Getter
@Setter
@NoArgsConstructor
public class WorkOrderOperation extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "work_order_id", nullable = false)
    private WorkOrder workOrder;

    @Column(name = "sequence_no", nullable = false)
    private Integer sequenceNo = 0;

    @Column(nullable = false, length = 1000)
    private String description;

    @Column(name = "estimated_hours", nullable = false, precision = 9, scale = 2)
    private BigDecimal estimatedHours = BigDecimal.ZERO;

    @Column(name = "actual_hours", nullable = false, precision = 9, scale = 2)
    private BigDecimal actualHours = BigDecimal.ZERO;
}
