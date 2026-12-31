package com.shelfsense.entity;

import com.shelfsense.enums.WasteReason;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "waste_records")
public class WasteRecord {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    public Long productId;
    public Long batchId;

    @Column(precision = 12, scale = 3)
    public BigDecimal quantity;

    @Column(precision = 12, scale = 2)
    public BigDecimal unitCost;

    @Column(precision = 12, scale = 2)
    public BigDecimal totalLossValue;

    @Enumerated(EnumType.STRING)
    public WasteReason wasteReason;

    public String notes;
    public Long recordedBy;
    public Instant createdAt;

    protected WasteRecord() {}

    public WasteRecord(
            Long productId,
            Long batchId,
            BigDecimal quantity,
            BigDecimal unitCost,
            BigDecimal totalLossValue,
            WasteReason wasteReason,
            String notes,
            Long recordedBy,
            Instant createdAt) {
        this.productId = productId;
        this.batchId = batchId;
        this.quantity = quantity;
        this.unitCost = unitCost;
        this.totalLossValue = totalLossValue;
        this.wasteReason = wasteReason;
        this.notes = notes;
        this.recordedBy = recordedBy;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public Long getProductId() {
        return productId;
    }

    public Long getBatchId() {
        return batchId;
    }

    public BigDecimal getQuantity() {
        return quantity;
    }

    public BigDecimal getUnitCost() {
        return unitCost;
    }

    public BigDecimal getTotalLossValue() {
        return totalLossValue;
    }

    public WasteReason getWasteReason() {
        return wasteReason;
    }

    public String getNotes() {
        return notes;
    }

    public Long getRecordedBy() {
        return recordedBy;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
