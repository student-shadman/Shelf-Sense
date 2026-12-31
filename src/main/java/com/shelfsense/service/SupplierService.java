package com.shelfsense.service;

import static com.shelfsense.util.Rules.*;

import com.shelfsense.entity.Supplier;
import com.shelfsense.entity.SupplierProductOffer;
import com.shelfsense.enums.UnitType;
import com.shelfsense.repository.ProductRepository;
import com.shelfsense.repository.SupplierProductOfferRepository;
import com.shelfsense.repository.SupplierRepository;
import com.shelfsense.util.UnitConverter;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;

@Service
public class SupplierService {
    private final SupplierRepository supplier;
    private final SupplierProductOfferRepository supplierProductOffer;
    private final ProductRepository product;
    private final Clock clock;

    public SupplierService(
            SupplierRepository supplier,
            SupplierProductOfferRepository supplierProductOffer,
            ProductRepository product,
            Clock clock) {
        this.supplier = supplier;
        this.supplierProductOffer = supplierProductOffer;
        this.product = product;
        this.clock = clock;
    }

    @Transactional
    public Supplier save(
            Long id,
            String name,
            String contact,
            String phone,
            String email,
            String address,
            int lead,
            BigDecimal rating,
            boolean active) {
        require(
                lead >= 0
                        && rating.compareTo(BigDecimal.ONE) >= 0
                        && rating.compareTo(BigDecimal.valueOf(5)) <= 0,
                "Use a rating from 1 to 5 and non-negative delivery days.");
        var s =
                new Supplier(
                        required(name),
                        clean(contact),
                        clean(phone),
                        clean(email),
                        clean(address),
                        lead,
                        decimal(rating, 2),
                        active,
                        clock.instant());
        if (id != null) {
            var previous = found(supplier.findById(id));
            s.createdAt = previous.createdAt;
            s.id = id;
        }
        return supplier.save(s);
    }

    @Transactional
    public SupplierProductOffer offer(
            Long supplierId,
            Long productId,
            BigDecimal size,
            UnitType unit,
            BigDecimal price,
            int lead,
            String notes) {
        var p = found(product.findById(productId));
        var s = found(supplier.findById(supplierId));
        require(s.active && p.active && lead >= 0, "Select active records and a valid lead time.");
        var base = UnitConverter.base(unit);
        require(
                base == UnitConverter.base(p.unitType),
                "Offer and product must use compatible units.");
        var normalized = UnitConverter.normalize(decimal(price, 2), decimal(size, 3), unit);
        require(
                normalized.signum() > 0 && normalized.compareTo(BigDecimal.valueOf(100000000)) < 0,
                "Check price and pack size.");
        return supplierProductOffer.save(
                new SupplierProductOffer(
                        s.id,
                        p.id,
                        size,
                        unit,
                        price,
                        base,
                        normalized,
                        lead,
                        LocalDate.now(clock),
                        clean(notes)));
    }
}
