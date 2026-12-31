package com.shelfsense.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "stock_batches")
public class StockBatch {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    public Long productId;
    public Long supplierId;
    public String batchNumber;
    public LocalDate receivedDate;
    public LocalDate useByDate;
    public LocalDate bestBeforeDate;

    @Column(precision = 12, scale = 3)
    public BigDecimal initialQuantity;

    @Column(precision = 12, scale = 3)
    public BigDecimal availableQuantity;

    @Column(precision = 12, scale = 2)
    public BigDecimal purchaseCost;

    @Version public Long version;
    public Instant createdAt;

    protected StockBatch() {}

    public StockBatch(
            Long productId,
            Long supplierId,
            String batchNumber,
            LocalDate receivedDate,
            LocalDate useByDate,
            LocalDate bestBeforeDate,
            BigDecimal initialQuantity,
            BigDecimal availableQuantity,
            BigDecimal purchaseCost,
            Instant createdAt) {
        this.productId = productId;
        this.supplierId = supplierId;
        this.batchNumber = batchNumber;
        this.receivedDate = receivedDate;
        this.useByDate = useByDate;
        this.bestBeforeDate = bestBeforeDate;
        this.initialQuantity = initialQuantity;
        this.availableQuantity = availableQuantity;
        this.purchaseCost = purchaseCost;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public Long getProductId() {
        return productId;
    }

    public Long getSupplierId() {
        return supplierId;
    }

    public String getBatchNumber() {
        return batchNumber;
    }

    public LocalDate getReceivedDate() {
        return receivedDate;
    }

    public LocalDate getUseByDate() {
        return useByDate;
    }

    public LocalDate getBestBeforeDate() {
        return bestBeforeDate;
    }

    public BigDecimal getInitialQuantity() {
        return initialQuantity;
    }

    public BigDecimal getAvailableQuantity() {
        return availableQuantity;
    }

    public BigDecimal getPurchaseCost() {
        return purchaseCost;
    }

    public Long getVersion() {
        return version;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
