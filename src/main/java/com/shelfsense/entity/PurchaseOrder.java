package com.shelfsense.entity;

import com.shelfsense.enums.PurchaseOrderStatus;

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
import java.time.LocalDate;

@Entity
@Table(name = "purchase_orders")
public class PurchaseOrder {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    public String poNumber;
    public Long supplierId;
    public LocalDate orderDate;
    public LocalDate expectedDeliveryDate;
    public LocalDate receivedDate;

    @Enumerated(EnumType.STRING)
    public PurchaseOrderStatus status;

    @Column(precision = 12, scale = 2)
    public BigDecimal totalAmount;

    public String notes;
    public Long createdBy;
    public Instant createdAt;

    protected PurchaseOrder() {}

    public PurchaseOrder(
            String poNumber,
            Long supplierId,
            LocalDate orderDate,
            LocalDate expectedDeliveryDate,
            LocalDate receivedDate,
            PurchaseOrderStatus status,
            BigDecimal totalAmount,
            String notes,
            Long createdBy,
            Instant createdAt) {
        this.poNumber = poNumber;
        this.supplierId = supplierId;
        this.orderDate = orderDate;
        this.expectedDeliveryDate = expectedDeliveryDate;
        this.receivedDate = receivedDate;
        this.status = status;
        this.totalAmount = totalAmount;
        this.notes = notes;
        this.createdBy = createdBy;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public String getPoNumber() {
        return poNumber;
    }

    public Long getSupplierId() {
        return supplierId;
    }

    public LocalDate getOrderDate() {
        return orderDate;
    }

    public LocalDate getExpectedDeliveryDate() {
        return expectedDeliveryDate;
    }

    public LocalDate getReceivedDate() {
        return receivedDate;
    }

    public PurchaseOrderStatus getStatus() {
        return status;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public String getNotes() {
        return notes;
    }

    public Long getCreatedBy() {
        return createdBy;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
