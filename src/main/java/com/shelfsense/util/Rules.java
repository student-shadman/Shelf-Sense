package com.shelfsense.util;

import com.shelfsense.entity.Product;
import com.shelfsense.exception.BusinessRuleException;
import com.shelfsense.exception.ResourceNotFoundException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Optional;

public final class Rules {
    private Rules() {}

    public static final BigDecimal ZERO = BigDecimal.ZERO;

    public static void require(boolean ok, String message) {
        if (!ok) throw new BusinessRuleException(message);
    }

    public static <T> T found(Optional<T> item) {
        return item.orElseThrow(() -> new ResourceNotFoundException("Record not found."));
    }

    public static String clean(String value) {
        if (value == null || value.isBlank()) return null;
        require(value.strip().length() <= 255, "Text cannot exceed 255 characters.");
        return value.strip();
    }

    public static String required(String value) {
        var text = clean(value);
        require(text != null, "Please fill in all required fields.");
        return text;
    }

    public static BigDecimal money(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.HALF_UP);
    }

    public static BigDecimal decimal(BigDecimal value, int scale) {
        require(
                value != null
                        && value.signum() >= 0
                        && value.stripTrailingZeros().scale() <= scale
                        && value.precision() - value.scale() <= 12 - scale,
                "Invalid value. Use up to " + scale + " decimal places.");
        return value.setScale(scale);
    }

    public static BigDecimal quantity(Product product, BigDecimal value) {
        decimal(value, 3);
        require(
                value.signum() > 0
                        && (product.allowFractionalQty || value.stripTrailingZeros().scale() <= 0),
                product.name
                        + " requires a positive "
                        + (product.allowFractionalQty ? "quantity." : "whole quantity."));
        return value;
    }
}
