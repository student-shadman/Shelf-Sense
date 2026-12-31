package com.shelfsense.service;

import static com.shelfsense.util.Rules.*;

import com.shelfsense.entity.AlertThresholdConfig;
import com.shelfsense.entity.StockBatch;
import com.shelfsense.entity.User;
import com.shelfsense.entity.WasteRecord;
import com.shelfsense.enums.ExpiryStatus;
import com.shelfsense.enums.MovementType;
import com.shelfsense.enums.WasteReason;
import com.shelfsense.repository.AlertThresholdConfigRepository;
import com.shelfsense.repository.ProductRepository;
import com.shelfsense.repository.StockBatchRepository;
import com.shelfsense.repository.WasteRecordRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Locale;

@Service
public class ExpiryAndWasteService {
    private final StockBatchRepository stockBatch;
    private final ProductRepository product;
    private final AlertThresholdConfigRepository alertThresholdConfig;
    private final WasteRecordRepository wasteRecord;
    private final InventoryService inventory;
    private final AuditService audit;
    private final Clock clock;

    public ExpiryAndWasteService(
            StockBatchRepository stockBatch,
            ProductRepository product,
            AlertThresholdConfigRepository alertThresholdConfig,
            WasteRecordRepository wasteRecord,
            InventoryService inventory,
            AuditService audit,
            Clock clock) {
        this.stockBatch = stockBatch;
        this.product = product;
        this.alertThresholdConfig = alertThresholdConfig;
        this.wasteRecord = wasteRecord;
        this.inventory = inventory;
        this.audit = audit;
        this.clock = clock;
    }

    public AlertThresholdConfig policy() {
        return found(alertThresholdConfig.findById(1L));
    }

    @Transactional
    public void configure(int critical, int warning, int upcoming, boolean allow, User actor) {
        require(
                critical >= 0 && warning > critical && upcoming > warning,
                "Use ascending, non-negative thresholds.");
        var c = policy();
        c.criticalDays = critical;
        c.warningDays = warning;
        c.upcomingDays = upcoming;
        c.allowBestBeforeSaleWithWarning = allow;
        c.updatedAt = clock.instant();
        audit.log(
                actor.email,
                "POLICY_CHANGED",
                "Policy",
                c.id,
                critical
                        + " / "
                        + warning
                        + " / "
                        + upcoming
                        + " • Allow past best before: "
                        + allow);
    }

    public record Status(
            ExpiryStatus level,
            String label,
            String type,
            LocalDate date,
            Long days,
            boolean blocked) {}

    public Status classify(StockBatch b, LocalDate today, AlertThresholdConfig c) {
        boolean use =
                b.useByDate != null
                        && (b.bestBeforeDate == null
                                || !b.bestBeforeDate.isBefore(b.useByDate)
                                || b.useByDate.isBefore(today));
        LocalDate date = use ? b.useByDate : b.bestBeforeDate;
        Long days = date == null ? null : java.time.temporal.ChronoUnit.DAYS.between(today, date);
        var level =
                days == null
                        ? ExpiryStatus.SAFE
                        : days < 0
                                ? ExpiryStatus.EXPIRED
                                : days <= c.criticalDays
                                        ? ExpiryStatus.CRITICAL
                                        : days <= c.warningDays
                                                ? ExpiryStatus.WARNING
                                                : days <= c.upcomingDays
                                                        ? ExpiryStatus.UPCOMING
                                                        : ExpiryStatus.SAFE;
        String label =
                level == ExpiryStatus.EXPIRED
                        ? (use ? "Expired (Use By)" : "Past Best Before")
                        : level.name().charAt(0)
                                + level.name().substring(1).toLowerCase(Locale.ROOT);
        return new Status(
                level,
                label,
                date == null ? "Undated" : use ? "Use By" : "Best Before",
                date,
                days,
                !FefoAllocationService.eligible(b, today, c.allowBestBeforeSaleWithWarning));
    }

    @Transactional
    public WasteRecord writeOff(
            Long id, BigDecimal qty, WasteReason reason, String notes, User actor) {
        StockBatch b = found(stockBatch.lockById(id));
        LocalDate today = LocalDate.now(clock);
        if (reason == WasteReason.EXPIRED_USE_BY)
            require(FefoAllocationService.past(b.useByDate, today), "Use By has not passed.");
        if (reason == WasteReason.EXPIRED_BEST_BEFORE)
            require(
                    FefoAllocationService.past(b.bestBeforeDate, today),
                    "Best Before has not passed.");
        quantity(found(product.findById(b.productId)), qty);
        return record(b, qty, reason, notes, actor);
    }

    WasteRecord record(StockBatch b, BigDecimal qty, WasteReason reason, String notes, User actor) {
        var waste =
                wasteRecord.save(
                        new WasteRecord(
                                b.productId,
                                b.id,
                                qty,
                                b.purchaseCost,
                                money(b.purchaseCost.multiply(qty)),
                                reason,
                                clean(notes),
                                actor.id,
                                clock.instant()));
        boolean expired =
                reason == WasteReason.EXPIRED_USE_BY || reason == WasteReason.EXPIRED_BEST_BEFORE;
        inventory.move(
                b,
                qty.negate(),
                expired ? MovementType.EXPIRED_OUT : MovementType.WASTE_OUT,
                "Waste",
                waste.id,
                reason.name(),
                actor,
                clock.instant());
        return waste;
    }
}
