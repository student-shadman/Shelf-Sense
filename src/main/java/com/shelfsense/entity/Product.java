package com.shelfsense.entity;

import com.shelfsense.enums.UnitType;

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
@Table(name = "products")
public class Product {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    public String sku;
    public String barcode;
    public String name;
    public String brand;
    public Long categoryId;

    @Enumerated(EnumType.STRING)
    public UnitType unitType;

    public String unitLabel;

    @Column(precision = 12, scale = 2)
    public BigDecimal sellingPrice;

    @Column(precision = 5, scale = 2)
    public BigDecimal gstRate;

    @Column(precision = 12, scale = 3)
    public BigDecimal avgDailyDemand;

    @Column(precision = 12, scale = 3)
    public BigDecimal safetyStock;

    public int defaultLeadTimeDays;

    @Column(precision = 12, scale = 2)
    public BigDecimal orderingCost;

    @Column(precision = 12, scale = 2)
    public BigDecimal holdingCostPerUnit;

    public boolean allowFractionalQty;
    public boolean active;
    public Instant createdAt;
    public Instant updatedAt;

    protected Product() {}

    public Product(
            String sku,
            String barcode,
            String name,
            String brand,
            Long categoryId,
            UnitType unitType,
            String unitLabel,
            BigDecimal sellingPrice,
            BigDecimal gstRate,
            BigDecimal avgDailyDemand,
            BigDecimal safetyStock,
            int defaultLeadTimeDays,
            BigDecimal orderingCost,
            BigDecimal holdingCostPerUnit,
            boolean allowFractionalQty,
            boolean active,
            Instant createdAt,
            Instant updatedAt) {
        this.sku = sku;
        this.barcode = barcode;
        this.name = name;
        this.brand = brand;
        this.categoryId = categoryId;
        this.unitType = unitType;
        this.unitLabel = unitLabel;
        this.sellingPrice = sellingPrice;
        this.gstRate = gstRate;
        this.avgDailyDemand = avgDailyDemand;
        this.safetyStock = safetyStock;
        this.defaultLeadTimeDays = defaultLeadTimeDays;
        this.orderingCost = orderingCost;
        this.holdingCostPerUnit = holdingCostPerUnit;
        this.allowFractionalQty = allowFractionalQty;
        this.active = active;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public Long getId() {
        return id;
    }

    public String getSku() {
        return sku;
    }

    public String getBarcode() {
        return barcode;
    }

    public String getName() {
        return name;
    }

    public String getBrand() {
        return brand;
    }

    public Long getCategoryId() {
        return categoryId;
    }

    public UnitType getUnitType() {
        return unitType;
    }

    public String getUnitLabel() {
        return unitLabel;
    }

    public BigDecimal getSellingPrice() {
        return sellingPrice;
    }

    public BigDecimal getGstRate() {
        return gstRate;
    }

    public BigDecimal getAvgDailyDemand() {
        return avgDailyDemand;
    }

    public BigDecimal getSafetyStock() {
        return safetyStock;
    }

    public int getDefaultLeadTimeDays() {
        return defaultLeadTimeDays;
    }

    public BigDecimal getOrderingCost() {
        return orderingCost;
    }

    public BigDecimal getHoldingCostPerUnit() {
        return holdingCostPerUnit;
    }

    public boolean getAllowFractionalQty() {
        return allowFractionalQty;
    }

    public boolean getActive() {
        return active;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
