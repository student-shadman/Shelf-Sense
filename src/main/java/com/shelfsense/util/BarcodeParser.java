package com.shelfsense.util;

import static com.shelfsense.util.Rules.*;

import com.shelfsense.exception.BusinessRuleException;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.regex.Pattern;

public final class BarcodeParser {
    public record Scan(String gtin, String batch, LocalDate bestBefore, LocalDate useBy) {}

    private static final Pattern AI = Pattern.compile("\\((01|10|15|17)\\)([^()]+)");

    public static Scan parse(String raw) {
        String code = required(raw);
        if (code.matches("[0-9]{8}|[0-9]{12,14}")) return new Scan(code, null, null, null);
        var matcher = AI.matcher(code);
        String gtin = null, lot = null;
        LocalDate best = null, use = null;
        int end = 0;
        while (matcher.find()) {
            require(matcher.start() == end, "Invalid GS1 barcode.");
            String value = matcher.group(2);
            switch (matcher.group(1)) {
                case "01" -> gtin = value;
                case "10" -> lot = value;
                case "15" -> best = date(value);
                case "17" -> use = date(value);
            }
            end = matcher.end();
        }
        require(
                end == code.length() && gtin != null && gtin.matches("[0-9]{14}"),
                "Scan an EAN, UPC or GS1 code.");
        return new Scan(gtin, lot, best, use);
    }

    private static LocalDate date(String value) {
        require(value.matches("[0-9]{6}"), "Invalid GS1 date.");
        try {
            var month =
                    YearMonth.of(
                            2000 + Integer.parseInt(value.substring(0, 2)),
                            Integer.parseInt(value.substring(2, 4)));
            int day = Integer.parseInt(value.substring(4));
            return day == 0 ? month.atEndOfMonth() : month.atDay(day);
        } catch (DateTimeException e) {
            throw new BusinessRuleException("Invalid GS1 date.");
        }
    }
}
