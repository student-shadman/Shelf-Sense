package com.shelfsense.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "purchase_order_items")
public class PurchaseOrderItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    public Long purchaseOrderId;
    public Long productId;

    @Column(precision = 12, scale = 3)
    public BigDecimal quantity;

    @Column(precision = 12, scale = 2)
    public BigDecimal unitCost;

    public String batchNumber;
    public LocalDate useByDate;
    public LocalDate bestBeforeDate;

    @Column(precision = 12, scale = 2)
    public BigDecimal lineTotal;

    protected PurchaseOrderItem() {}

    public PurchaseOrderItem(
            Long purchaseOrderId,
            Long productId,
            BigDecimal quantity,
            BigDecimal unitCost,
            String batchNumber,
            LocalDate useByDate,
            LocalDate bestBeforeDate,
            BigDecimal lineTotal) {
        this.purchaseOrderId = purchaseOrderId;
        this.productId = productId;
        this.quantity = quantity;
        this.unitCost = unitCost;
        this.batchNumber = batchNumber;
        this.useByDate = useByDate;
        this.bestBeforeDate = bestBeforeDate;
        this.lineTotal = lineTotal;
    }

    public Long getId() {
        return id;
    }

    public Long getPurchaseOrderId() {
        return purchaseOrderId;
    }

    public Long getProductId() {
        return productId;
    }

    public BigDecimal getQuantity() {
        return quantity;
    }

    public BigDecimal getUnitCost() {
        return unitCost;
    }

    public String getBatchNumber() {
        return batchNumber;
    }

    public LocalDate getUseByDate() {
        return useByDate;
    }

    public LocalDate getBestBeforeDate() {
        return bestBeforeDate;
    }

    public BigDecimal getLineTotal() {
        return lineTotal;
    }
}
