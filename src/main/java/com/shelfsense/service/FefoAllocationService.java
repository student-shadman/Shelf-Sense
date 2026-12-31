package com.shelfsense.service;

import static com.shelfsense.util.Rules.*;

import com.shelfsense.entity.StockBatch;
import com.shelfsense.exception.InsufficientStockException;

import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
public class FefoAllocationService {

    public record Pick(StockBatch batch, BigDecimal quantity, boolean pastBestBefore) {}

    public static LocalDate effective(StockBatch b) {
        return b.useByDate != null ? b.useByDate : b.bestBeforeDate;
    }

    public static boolean past(LocalDate date, LocalDate today) {
        return date != null && date.isBefore(today);
    }

    public static boolean eligible(StockBatch b, LocalDate today, boolean allowPastBest) {
        return !past(b.useByDate, today) && (allowPastBest || !past(b.bestBeforeDate, today));
    }

    public static final Comparator<StockBatch> ORDER =
            Comparator.comparing(
                            FefoAllocationService::effective,
                            Comparator.nullsLast(Comparator.naturalOrder()))
                    .thenComparing(b -> b.receivedDate)
                    .thenComparing(b -> b.id);

    public List<Pick> allocate(
            List<StockBatch> batches,
            BigDecimal requested,
            LocalDate today,
            boolean allowPastBest) {
        require(requested.signum() > 0, "Enter a positive quantity.");
        BigDecimal remaining = requested, blocked = ZERO;
        List<Pick> picks = new ArrayList<>();
        for (var batch : batches.stream().sorted(ORDER).toList()) {
            if (!eligible(batch, today, allowPastBest)) {
                blocked = blocked.add(batch.availableQuantity);
                continue;
            }
            BigDecimal take = batch.availableQuantity.min(remaining);
            if (take.signum() > 0) {
                picks.add(new Pick(batch, take, past(batch.bestBeforeDate, today)));
                remaining = remaining.subtract(take);
            }
            if (remaining.signum() == 0) return picks;
        }
        throw new InsufficientStockException(
                "Sellable: "
                        + requested.subtract(remaining).toPlainString()
                        + ". Blocked by expiry policy: "
                        + blocked.toPlainString()
                        + ". Requested: "
                        + requested.toPlainString()
                        + ".");
    }
}
