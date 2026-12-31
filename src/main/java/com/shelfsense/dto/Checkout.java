package com.shelfsense.dto;

import com.shelfsense.enums.PaymentMethod;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

public record Checkout(
        @NotEmpty @Size(max = 100) List<@NotNull @Valid Line> lines,
        @NotNull @PositiveOrZero @Digits(integer = 10, fraction = 2) BigDecimal discount,
        @NotNull PaymentMethod payment,
        @Size(max = 100) String customer,
        @Size(max = 25) String phone,
        boolean acceptBestBefore) {
    public record Line(
            @NotNull @Positive Long productId,
            @NotNull @Positive @Digits(integer = 9, fraction = 3) BigDecimal qty) {}
}
