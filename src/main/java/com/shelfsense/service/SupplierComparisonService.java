package com.shelfsense.service;

import static com.shelfsense.util.Rules.*;

import com.shelfsense.entity.Supplier;
import com.shelfsense.entity.SupplierProductOffer;
import com.shelfsense.repository.SupplierProductOfferRepository;
import com.shelfsense.repository.SupplierRepository;

import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class SupplierComparisonService {
    private final SupplierRepository supplier;
    private final SupplierProductOfferRepository supplierProductOffer;
    private final Clock clock;

    public SupplierComparisonService(
            SupplierRepository supplier,
            SupplierProductOfferRepository supplierProductOffer,
            Clock clock) {
        this.supplier = supplier;
        this.supplierProductOffer = supplierProductOffer;
        this.clock = clock;
    }

    public record Choice(
            Supplier supplier,
            SupplierProductOffer offer,
            BigDecimal score,
            boolean lowest,
            boolean best) {}

    public Map<Long, List<Choice>> compare() {
        Map<Long, Supplier> vendors = new HashMap<>();
        supplier.findAll().stream().filter(s -> s.active).forEach(s -> vendors.put(s.id, s));
        var groups =
                supplierProductOffer.findAll().stream()
                        .filter(
                                o ->
                                        vendors.containsKey(o.supplierId)
                                                && !o.effectiveDate.isAfter(LocalDate.now(clock)))
                        .collect(java.util.stream.Collectors.groupingBy(o -> o.productId));
        Map<Long, List<Choice>> result = new HashMap<>();
        groups.forEach(
                (id, offers) -> {
                    var min =
                            offers.stream()
                                    .map(o -> o.normalizedUnitPrice)
                                    .min(BigDecimal::compareTo)
                                    .orElseThrow();
                    int fastest = offers.stream().mapToInt(o -> o.leadTimeDays).min().orElseThrow();
                    List<Choice> ranked = new ArrayList<>();
                    for (var o : offers) {
                        var s = vendors.get(o.supplierId);
                        var price =
                                min.multiply(BigDecimal.valueOf(70))
                                        .divide(o.normalizedUnitPrice, 6, RoundingMode.HALF_UP);
                        var speed =
                                BigDecimal.valueOf(15L * (fastest + 1L))
                                        .divide(
                                                BigDecimal.valueOf(o.leadTimeDays + 1L),
                                                6,
                                                RoundingMode.HALF_UP);
                        var score =
                                price.add(speed)
                                        .add(s.reliabilityScore.multiply(BigDecimal.valueOf(3)));
                        ranked.add(
                                new Choice(
                                        s,
                                        o,
                                        money(score),
                                        min.compareTo(o.normalizedUnitPrice) == 0,
                                        false));
                    }
                    ranked.sort(
                            Comparator.comparing(Choice::score)
                                    .reversed()
                                    .thenComparing(c -> c.offer.normalizedUnitPrice)
                                    .thenComparing(c -> c.offer.id));
                    var top = ranked.get(0);
                    ranked.set(0, new Choice(top.supplier, top.offer, top.score, top.lowest, true));
                    result.put(id, ranked);
                });
        return result;
    }
}
