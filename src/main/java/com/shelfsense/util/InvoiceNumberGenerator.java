package com.shelfsense.util;

import static com.shelfsense.util.Rules.*;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.Locale;

@Service
public class InvoiceNumberGenerator {
    private final JdbcTemplate jdbc;

    public InvoiceNumberGenerator(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public String next(LocalDate date) {
        // Serialize first invoice and increments alike on the permanent policy row.
        jdbc.queryForObject(
                "select id from alert_threshold_config where id=1 for update", Long.class);
        if (jdbc.update(
                        "update invoice_counters set last_number=last_number+1 where"
                            + " business_day=?",
                        date)
                == 0) jdbc.update("insert into invoice_counters values (?,1)", date);
        Long value =
                jdbc.queryForObject(
                        "select last_number from invoice_counters where business_day=?",
                        Long.class,
                        date);
        return "SS-"
                + date.format(java.time.format.DateTimeFormatter.BASIC_ISO_DATE)
                + "-"
                + String.format(Locale.ROOT, "%04d", value);
    }
}
