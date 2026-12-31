package com.shelfsense.service;

import static com.shelfsense.util.Rules.*;

import com.shelfsense.entity.Sale;
import com.shelfsense.enums.ExpiryStatus;
import com.shelfsense.repository.SaleItemBatchAllocationRepository;
import com.shelfsense.repository.SaleItemRepository;
import com.shelfsense.repository.SaleRepository;
import com.shelfsense.repository.SalesReturnItemRepository;
import com.shelfsense.repository.SalesReturnRepository;
import com.shelfsense.repository.WasteRecordRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

@Service
public class ReportService {
    private final SaleRepository sale;
    private final SaleItemRepository saleItem;
    private final SaleItemBatchAllocationRepository saleItemBatchAllocation;
    private final SalesReturnRepository salesReturn;
    private final SalesReturnItemRepository salesReturnItem;
    private final WasteRecordRepository wasteRecord;
    private final Clock clock;

    public ReportService(
            SaleRepository sale,
            SaleItemRepository saleItem,
            SaleItemBatchAllocationRepository saleItemBatchAllocation,
            SalesReturnRepository salesReturn,
            SalesReturnItemRepository salesReturnItem,
            WasteRecordRepository wasteRecord,
            Clock clock) {
        this.sale = sale;
        this.saleItem = saleItem;
        this.saleItemBatchAllocation = saleItemBatchAllocation;
        this.salesReturn = salesReturn;
        this.salesReturnItem = salesReturnItem;
        this.wasteRecord = wasteRecord;
        this.clock = clock;
    }

    public record Day(String label, BigDecimal revenue, BigDecimal profit) {}

    public record Report(
            List<Day> trend,
            Day today,
            Map<String, Long> distribution,
            Map<String, BigDecimal> losses,
            List<RestockingService.Row> top,
            List<RestockingService.Row> slow,
            BigDecimal loss) {}

    @Transactional(readOnly = true)
    public Report build(RestockingService.Catalog catalog) {
        var today = LocalDate.now(clock);
        Map<Long, Long> saleIds = new HashMap<>();
        Map<Long, BigDecimal> costs = new HashMap<>();
        Map<Long, BigDecimal> returnedCosts = new HashMap<>();
        Map<String, BigDecimal> snapshots = new HashMap<>();
        saleItem.findAll().forEach(l -> saleIds.put(l.id, l.saleId));
        for (var a : saleItemBatchAllocation.findAll()) {
            costs.merge(
                    saleIds.get(a.saleItemId),
                    a.unitCostSnapshot.multiply(a.allocatedQuantity),
                    BigDecimal::add);
            snapshots.put(a.saleItemId + "-" + a.batchId, a.unitCostSnapshot);
        }
        for (var r : salesReturnItem.findAll())
            returnedCosts.merge(
                    r.salesReturnId,
                    snapshots.get(r.saleItemId + "-" + r.batchId).multiply(r.quantity),
                    BigDecimal::add);
        Map<LocalDate, BigDecimal> revenue = new HashMap<>(), profit = new HashMap<>();
        Map<Long, Sale> bills = new HashMap<>();
        for (var s : sale.findAll()) {
            var date = LocalDate.ofInstant(s.createdAt, clock.getZone());
            bills.put(s.id, s);
            revenue.merge(date, s.totalAmount, BigDecimal::add);
            profit.merge(
                    date,
                    s.totalAmount.subtract(s.taxAmount).subtract(costs.getOrDefault(s.id, ZERO)),
                    BigDecimal::add);
        }
        for (var r : salesReturn.findAll()) {
            var date = LocalDate.ofInstant(r.createdAt, clock.getZone());
            var s = bills.get(r.saleId);
            var tax =
                    s.totalAmount.signum() == 0
                            ? ZERO
                            : s.taxAmount
                                    .multiply(r.refundAmount)
                                    .divide(s.totalAmount, 2, RoundingMode.HALF_UP);
            revenue.merge(date, r.refundAmount.negate(), BigDecimal::add);
            profit.merge(
                    date,
                    returnedCosts.getOrDefault(r.id, ZERO).add(tax).subtract(r.refundAmount),
                    BigDecimal::add);
        }
        List<Day> days = new ArrayList<>();
        for (int i = 6; i >= 0; i--) {
            var day = today.minusDays(i);
            days.add(
                    new Day(
                            day.format(
                                    java.time.format.DateTimeFormatter.ofPattern(
                                            "dd MMM", Locale.ENGLISH)),
                            money(revenue.getOrDefault(day, ZERO)),
                            money(profit.getOrDefault(day, ZERO))));
        }
        Map<String, Long> counts = new LinkedHashMap<>();
        for (var e : ExpiryStatus.values()) counts.put(e.name(), 0L);
        catalog.lots().stream()
                .filter(l -> l.batch().availableQuantity.signum() > 0)
                .forEach(l -> counts.merge(l.status().level().name(), 1L, Long::sum));
        Map<String, BigDecimal> losses = new TreeMap<>();
        wasteRecord
                .findAll()
                .forEach(
                        w -> losses.merge(w.wasteReason.name(), w.totalLossValue, BigDecimal::add));
        var top =
                catalog.rows().stream()
                        .filter(r -> r.sold().signum() > 0)
                        .sorted(Comparator.comparing(RestockingService.Row::sold).reversed())
                        .limit(8)
                        .toList();
        var slow =
                catalog.rows().stream()
                        .filter(
                                r ->
                                        r.sellable().signum() > 0
                                                && r.sold().compareTo(BigDecimal.ONE) <= 0)
                        .toList();
        return new Report(
                days,
                days.get(6),
                counts,
                losses,
                top,
                slow,
                losses.values().stream().reduce(ZERO, BigDecimal::add));
    }
}
