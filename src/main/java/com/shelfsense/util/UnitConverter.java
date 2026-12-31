package com.shelfsense.util;

import static com.shelfsense.util.Rules.*;

import com.shelfsense.enums.UnitType;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class UnitConverter {
    public static UnitType base(UnitType unit) {
        return switch (unit) {
            case KG, GRAM -> UnitType.KG;
            case LITRE, ML -> UnitType.LITRE;
            case PACK, PCS -> UnitType.PCS;
        };
    }

    public static BigDecimal inBase(BigDecimal amount, UnitType unit) {
        return unit == UnitType.GRAM || unit == UnitType.ML ? amount.movePointLeft(3) : amount;
    }

    public static BigDecimal normalize(BigDecimal price, BigDecimal size, UnitType unit) {
        require(size.signum() > 0, "Pack size must be positive.");
        return price.divide(inBase(size, unit), 4, RoundingMode.HALF_UP);
    }
}
