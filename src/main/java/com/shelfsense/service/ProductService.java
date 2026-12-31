package com.shelfsense.service;

import static com.shelfsense.util.Rules.*;

import com.shelfsense.dto.ProductForm;
import com.shelfsense.entity.Product;
import com.shelfsense.entity.User;
import com.shelfsense.repository.CategoryRepository;
import com.shelfsense.repository.ProductRepository;
import com.shelfsense.util.BarcodeParser;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.Locale;

@Service
public class ProductService {
    private final ProductRepository product;
    private final CategoryRepository category;
    private final AuditService audit;
    private final Clock clock;

    public ProductService(
            ProductRepository product,
            CategoryRepository category,
            AuditService audit,
            Clock clock) {
        this.product = product;
        this.category = category;
        this.audit = audit;
        this.clock = clock;
    }

    @Transactional
    public Product save(ProductForm input, User actor) {
        var sku = required(input.sku()).toUpperCase(Locale.ROOT);
        var barcode = clean(input.barcode());
        require(
                product.findBySku(sku).filter(p -> !p.id.equals(input.id())).isEmpty(),
                "Duplicate SKU " + sku);
        if (barcode != null) {
            require(
                    barcode.matches("[0-9]{8}|[0-9]{12,14}"),
                    "Use an 8, 12, 13 or 14 digit barcode.");
            require(
                    product.findByBarcode(barcode).filter(p -> !p.id.equals(input.id())).isEmpty(),
                    "Duplicate barcode " + barcode);
        }
        found(category.findById(input.categoryId()));
        var price = decimal(input.sellingPrice(), 2);
        var gst = decimal(input.gstRate(), 2);
        require(
                gst.compareTo(BigDecimal.valueOf(100)) <= 0 && input.defaultLeadTimeDays() >= 0,
                "Check GST and lead time.");
        var p =
                new Product(
                        sku,
                        barcode,
                        required(input.name()),
                        clean(input.brand()),
                        input.categoryId(),
                        input.unitType(),
                        required(input.unitLabel()),
                        price,
                        gst,
                        decimal(input.avgDailyDemand(), 3),
                        decimal(input.safetyStock(), 3),
                        input.defaultLeadTimeDays(),
                        decimal(input.orderingCost(), 2),
                        decimal(input.holdingCostPerUnit(), 2),
                        input.allowFractionalQty(),
                        input.active(),
                        clock.instant(),
                        clock.instant());
        if (input.id() != null) {
            var old = found(product.lockById(input.id()));
            require(
                    old.unitType == p.unitType && old.allowFractionalQty == p.allowFractionalQty,
                    "Stock units are fixed. Create a separate SKU for a different unit.");
            p.id = old.id;
            p.createdAt = old.createdAt;
            if (old.sellingPrice.compareTo(price) != 0)
                audit.log(
                        actor.email,
                        "PRICE_CHANGED",
                        "Product",
                        old.id,
                        old.sellingPrice + " → " + price);
        }
        return product.save(p);
    }

    public record Lookup(Long id, String name, BarcodeParser.Scan scan) {}

    public Lookup lookup(String code) {
        var scan = BarcodeParser.parse(code);
        String gtin = scan.gtin();
        var match = product.findByBarcode(gtin);
        while (match.isEmpty() && gtin.startsWith("0") && gtin.length() > 8) {
            gtin = gtin.substring(1);
            match = product.findByBarcode(gtin);
        }
        var p = found(match.filter(x -> x.active));
        return new Lookup(p.id, p.name, scan);
    }
}
