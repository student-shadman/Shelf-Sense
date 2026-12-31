package com.shelfsense.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;

@Entity
@Table(name = "sales_return_items")
public class SalesReturnItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    public Long salesReturnId;
    public Long saleItemId;
    public Long batchId;

    @Column(precision = 12, scale = 3)
    public BigDecimal quantity;

    public boolean restocked;

    protected SalesReturnItem() {}

    public SalesReturnItem(
            Long salesReturnId,
            Long saleItemId,
            Long batchId,
            BigDecimal quantity,
            boolean restocked) {
        this.salesReturnId = salesReturnId;
        this.saleItemId = saleItemId;
        this.batchId = batchId;
        this.quantity = quantity;
        this.restocked = restocked;
    }

    public Long getId() {
        return id;
    }

    public Long getSalesReturnId() {
        return salesReturnId;
    }

    public Long getSaleItemId() {
        return saleItemId;
    }

    public Long getBatchId() {
        return batchId;
    }

    public BigDecimal getQuantity() {
        return quantity;
    }

    public boolean getRestocked() {
        return restocked;
    }
}
