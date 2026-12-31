package com.shelfsense.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "sales_returns")
public class SalesReturn {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    public String returnNumber;
    public Long saleId;
    public Long processedBy;
    public String reason;

    @Column(precision = 12, scale = 2)
    public BigDecimal refundAmount;

    public Instant createdAt;

    protected SalesReturn() {}

    public SalesReturn(
            String returnNumber,
            Long saleId,
            Long processedBy,
            String reason,
            BigDecimal refundAmount,
            Instant createdAt) {
        this.returnNumber = returnNumber;
        this.saleId = saleId;
        this.processedBy = processedBy;
        this.reason = reason;
        this.refundAmount = refundAmount;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public String getReturnNumber() {
        return returnNumber;
    }

    public Long getSaleId() {
        return saleId;
    }

    public Long getProcessedBy() {
        return processedBy;
    }

    public String getReason() {
        return reason;
    }

    public BigDecimal getRefundAmount() {
        return refundAmount;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
