package com.shelfsense.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;

@Entity
@Table(name = "sale_items")
public class SaleItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    public Long saleId;
    public Long productId;
    public String productName;

    @Column(precision = 12, scale = 3)
    public BigDecimal quantity;

    @Column(precision = 12, scale = 2)
    public BigDecimal unitSellingPrice;

    @Column(precision = 5, scale = 2)
    public BigDecimal taxRate;

    @Column(precision = 12, scale = 2)
    public BigDecimal taxAmount;

    @Column(precision = 12, scale = 2)
    public BigDecimal lineTotal;

    @Column(precision = 12, scale = 3)
    public BigDecimal returnedQuantity;

    protected SaleItem() {}

    public SaleItem(
            Long saleId,
            Long productId,
            String productName,
            BigDecimal quantity,
            BigDecimal unitSellingPrice,
            BigDecimal taxRate,
            BigDecimal taxAmount,
            BigDecimal lineTotal,
            BigDecimal returnedQuantity) {
        this.saleId = saleId;
        this.productId = productId;
        this.productName = productName;
        this.quantity = quantity;
        this.unitSellingPrice = unitSellingPrice;
        this.taxRate = taxRate;
        this.taxAmount = taxAmount;
        this.lineTotal = lineTotal;
        this.returnedQuantity = returnedQuantity;
    }

    public Long getId() {
        return id;
    }

    public Long getSaleId() {
        return saleId;
    }

    public Long getProductId() {
        return productId;
    }

    public String getProductName() {
        return productName;
    }

    public BigDecimal getQuantity() {
        return quantity;
    }

    public BigDecimal getUnitSellingPrice() {
        return unitSellingPrice;
    }

    public BigDecimal getTaxRate() {
        return taxRate;
    }

    public BigDecimal getTaxAmount() {
        return taxAmount;
    }

    public BigDecimal getLineTotal() {
        return lineTotal;
    }

    public BigDecimal getReturnedQuantity() {
        return returnedQuantity;
    }
}
