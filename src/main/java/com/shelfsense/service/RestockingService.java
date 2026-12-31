package com.shelfsense.service;

import static com.shelfsense.util.Rules.*;

import com.shelfsense.entity.Category;
import com.shelfsense.entity.Product;
import com.shelfsense.entity.PurchaseOrder;
import com.shelfsense.entity.StockBatch;
import com.shelfsense.entity.User;
import com.shelfsense.enums.MovementType;
import com.shelfsense.repository.CategoryRepository;
import com.shelfsense.repository.InventoryMovementRepository;
import com.shelfsense.repository.ProductRepository;
import com.shelfsense.repository.StockBatchRepository;
import com.shelfsense.util.UnitConverter;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

@Service
public class RestockingService {
    private final ProductRepository product;
    private final CategoryRepository category;
    private final StockBatchRepository stockBatch;
    private final InventoryMovementRepository inventoryMovement;
    private final ExpiryAndWasteService expiry;
    private final SupplierComparisonService comparison;
    private final PurchaseService purchase;
    private final Clock clock;

    public RestockingService(
            ProductRepository product,
            CategoryRepository category,
            StockBatchRepository stockBatch,
            InventoryMovementRepository inventoryMovement,
            ExpiryAndWasteService expiry,
            SupplierComparisonService comparison,
            PurchaseService purchase,
            Clock clock) {
        this.product = product;
        this.category = category;
        this.stockBatch = stockBatch;
        this.inventoryMovement = inventoryMovement;
        this.expiry = expiry;
        this.comparison = comparison;
        this.purchase = purchase;
        this.clock = clock;
    }

    public record Lot(StockBatch batch, Product product, ExpiryAndWasteService.Status status) {}

    public record Row(
            Product product,
            Category category,
            BigDecimal sellable,
            BigDecimal blocked,
            BigDecimal value,
            BigDecimal demand,
            int lead,
            BigDecimal rop,
            BigDecimal eoq,
            boolean low,
            BigDecimal suggested,
            SupplierComparisonService.Choice choice,
            BigDecimal cost,
            BigDecimal estimate,
            LocalDate next,
            boolean pastBest,
            BigDecimal sold) {}

    public record Catalog(
            Map<Long, Product> products,
            Map<Long, Category> categories,
            List<Row> rows,
            List<Lot> lots,
            Map<Long, List<SupplierComparisonService.Choice>> offers,
            long alerts,
            long reorders,
            long urgent,
            BigDecimal value) {}

    public static BigDecimal rop(BigDecimal demand, int lead, BigDecimal safety) {
        return demand.multiply(BigDecimal.valueOf(lead))
                .add(safety)
                .setScale(3, RoundingMode.CEILING);
    }

    public static BigDecimal eoq(BigDecimal demand, BigDecimal ordering, BigDecimal holding) {
        if (holding.signum() <= 0 || demand.signum() <= 0) return ZERO;
        return demand.multiply(BigDecimal.valueOf(730))
                .multiply(ordering)
                .divide(holding, MathContext.DECIMAL128)
                .sqrt(MathContext.DECIMAL128)
                .setScale(0, RoundingMode.CEILING);
    }

    @Transactional(readOnly = true)
    public Catalog catalog() {
        LocalDate today = LocalDate.now(clock);
        var policy = expiry.policy();
        var offers = comparison.compare();
        Map<Long, Product> products = new LinkedHashMap<>();
        Map<Long, Category> categories = new TreeMap<>();
        category.findAll().forEach(c -> categories.put(c.id, c));
        product.findAllByOrderByName().forEach(p -> products.put(p.id, p));
        var lots =
                stockBatch.findAll().stream()
                        .sorted(FefoAllocationService.ORDER)
                        .map(
                                b ->
                                        new Lot(
                                                b,
                                                products.get(b.productId),
                                                expiry.classify(b, today, policy)))
                        .toList();
        var grouped =
                lots.stream()
                        .collect(java.util.stream.Collectors.groupingBy(l -> l.batch.productId));
        Map<Long, BigDecimal> sold = new HashMap<>();
        inventoryMovement
                .findByMovementTypeAndCreatedAtGreaterThanEqual(
                        MovementType.SALE_OUT,
                        today.minusDays(29).atStartOfDay(clock.getZone()).toInstant())
                .forEach(m -> sold.merge(m.productId, m.quantityChange.negate(), BigDecimal::add));
        List<Row> rows = new ArrayList<>();
        BigDecimal value = ZERO;
        for (var p : products.values()) {
            BigDecimal available = ZERO, blocked = ZERO, worth = ZERO;
            LocalDate next = null;
            boolean pastBest = false;
            for (var lot : grouped.getOrDefault(p.id, List.of())) {
                var b = lot.batch;
                if (b.availableQuantity.signum() == 0) continue;
                if (lot.status.blocked() || !p.active) {
                    blocked = blocked.add(b.availableQuantity);
                    continue;
                }
                available = available.add(b.availableQuantity);
                worth = worth.add(b.availableQuantity.multiply(b.purchaseCost));
                if (next == null || (lot.status.date() != null && lot.status.date().isBefore(next)))
                    next = lot.status.date();
                pastBest |= FefoAllocationService.past(b.bestBeforeDate, today);
            }
            value = value.add(worth);
            var demand =
                    sold.containsKey(p.id)
                            ? sold.get(p.id).divide(BigDecimal.valueOf(30), MathContext.DECIMAL128)
                            : p.avgDailyDemand;
            var best = offers.containsKey(p.id) ? offers.get(p.id).get(0) : null;
            int lead = best == null ? p.defaultLeadTimeDays : best.offer().leadTimeDays;
            var point = rop(demand, lead, p.safetyStock);
            var economic = eoq(demand, p.orderingCost, p.holdingCostPerUnit);
            var suggested =
                    economic.max(point.subtract(available))
                            .setScale(p.allowFractionalQty ? 3 : 0, RoundingMode.CEILING);
            BigDecimal cost =
                    best == null
                            ? null
                            : money(
                                    UnitConverter.inBase(BigDecimal.ONE, p.unitType)
                                            .multiply(best.offer().normalizedUnitPrice));
            rows.add(
                    new Row(
                            p,
                            categories.get(p.categoryId),
                            available,
                            blocked,
                            money(worth),
                            demand.setScale(3, RoundingMode.HALF_UP),
                            lead,
                            point,
                            economic,
                            p.active && available.compareTo(point) <= 0,
                            suggested,
                            best,
                            cost,
                            best == null ? null : money(cost.multiply(suggested)),
                            next,
                            pastBest,
                            sold.getOrDefault(p.id, ZERO)));
        }
        long urgent =
                lots.stream()
                        .filter(
                                l ->
                                        l.batch.availableQuantity.signum() > 0
                                                && l.status.level().ordinal() <= 1)
                        .count();
        long reorders = rows.stream().filter(Row::low).count();
        return new Catalog(
                products,
                categories,
                rows,
                lots,
                offers,
                urgent + reorders,
                reorders,
                urgent,
                money(value));
    }

    @Transactional
    public PurchaseOrder draft(Long productId, User actor) {
        var row =
                found(
                        catalog().rows.stream()
                                .filter(r -> r.product.id.equals(productId))
                                .findFirst());
        require(
                row.low
                        && row.choice != null
                        && row.suggested.signum() > 0
                        && row.cost.signum() > 0,
                "Review the current order recommendation.");
        return purchase.draft(
                row.choice.supplier().id,
                productId,
                row.suggested,
                row.cost,
                LocalDate.now(clock).plusDays(row.lead),
                "Restocking recommendation",
                actor);
    }
}
