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
import java.time.LocalDate;

@Entity
@Table(name = "supplier_product_offers")
public class SupplierProductOffer {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    public Long supplierId;
    public Long productId;

    @Column(precision = 12, scale = 3)
    public BigDecimal packQuantity;

    @Enumerated(EnumType.STRING)
    public UnitType packUnit;

    @Column(precision = 12, scale = 2)
    public BigDecimal packPrice;

    @Enumerated(EnumType.STRING)
    public UnitType baseUnit;

    @Column(precision = 12, scale = 4)
    public BigDecimal normalizedUnitPrice;

    public int leadTimeDays;
    public LocalDate effectiveDate;
    public String notes;

    protected SupplierProductOffer() {}

    public SupplierProductOffer(
            Long supplierId,
            Long productId,
            BigDecimal packQuantity,
            UnitType packUnit,
            BigDecimal packPrice,
            UnitType baseUnit,
            BigDecimal normalizedUnitPrice,
            int leadTimeDays,
            LocalDate effectiveDate,
            String notes) {
        this.supplierId = supplierId;
        this.productId = productId;
        this.packQuantity = packQuantity;
        this.packUnit = packUnit;
        this.packPrice = packPrice;
        this.baseUnit = baseUnit;
        this.normalizedUnitPrice = normalizedUnitPrice;
        this.leadTimeDays = leadTimeDays;
        this.effectiveDate = effectiveDate;
        this.notes = notes;
    }

    public Long getId() {
        return id;
    }

    public Long getSupplierId() {
        return supplierId;
    }

    public Long getProductId() {
        return productId;
    }

    public BigDecimal getPackQuantity() {
        return packQuantity;
    }

    public UnitType getPackUnit() {
        return packUnit;
    }

    public BigDecimal getPackPrice() {
        return packPrice;
    }

    public UnitType getBaseUnit() {
        return baseUnit;
    }

    public BigDecimal getNormalizedUnitPrice() {
        return normalizedUnitPrice;
    }

    public int getLeadTimeDays() {
        return leadTimeDays;
    }

    public LocalDate getEffectiveDate() {
        return effectiveDate;
    }

    public String getNotes() {
        return notes;
    }
}
