package com.shelfsense.dto;

import com.shelfsense.enums.UnitType;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record ProductForm(
        Long id,
        @NotBlank String sku,
        String barcode,
        @NotBlank String name,
        String brand,
        @NotNull Long categoryId,
        @NotNull UnitType unitType,
        @NotBlank String unitLabel,
        @NotNull BigDecimal sellingPrice,
        @NotNull BigDecimal gstRate,
        @NotNull BigDecimal avgDailyDemand,
        @NotNull BigDecimal safetyStock,
        @Min(0) int defaultLeadTimeDays,
        @NotNull BigDecimal orderingCost,
        @NotNull BigDecimal holdingCostPerUnit,
        boolean allowFractionalQty,
        boolean active) {}
