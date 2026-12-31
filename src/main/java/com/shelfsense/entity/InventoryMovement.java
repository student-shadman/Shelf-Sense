package com.shelfsense.entity;

import com.shelfsense.enums.MovementType;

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
@Table(name = "inventory_movements")
@org.hibernate.annotations.Immutable
public class InventoryMovement {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    public Long productId;
    public Long batchId;

    @Enumerated(EnumType.STRING)
    public MovementType movementType;

    @Column(precision = 12, scale = 3)
    public BigDecimal quantityChange;

    @Column(precision = 12, scale = 3)
    public BigDecimal balanceAfter;

    public String referenceType;
    public Long referenceId;
    public String reason;
    public Long performedBy;
    public Instant createdAt;

    protected InventoryMovement() {}

    public InventoryMovement(
            Long productId,
            Long batchId,
            MovementType movementType,
            BigDecimal quantityChange,
            BigDecimal balanceAfter,
            String referenceType,
            Long referenceId,
            String reason,
            Long performedBy,
            Instant createdAt) {
        this.productId = productId;
        this.batchId = batchId;
        this.movementType = movementType;
        this.quantityChange = quantityChange;
        this.balanceAfter = balanceAfter;
        this.referenceType = referenceType;
        this.referenceId = referenceId;
        this.reason = reason;
        this.performedBy = performedBy;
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

    public MovementType getMovementType() {
        return movementType;
    }

    public BigDecimal getQuantityChange() {
        return quantityChange;
    }

    public BigDecimal getBalanceAfter() {
        return balanceAfter;
    }

    public String getReferenceType() {
        return referenceType;
    }

    public Long getReferenceId() {
        return referenceId;
    }

    public String getReason() {
        return reason;
    }

    public Long getPerformedBy() {
        return performedBy;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
