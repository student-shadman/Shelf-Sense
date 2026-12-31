package com.shelfsense.service;

import static com.shelfsense.util.Rules.*;

import com.shelfsense.dto.ProductForm;
import com.shelfsense.entity.User;
import com.shelfsense.enums.UnitType;
import com.shelfsense.exception.BusinessRuleException;
import com.shelfsense.exception.ResourceNotFoundException;
import com.shelfsense.repository.CategoryRepository;
import com.shelfsense.repository.InventoryMovementRepository;
import com.shelfsense.repository.ProductRepository;
import com.shelfsense.repository.SaleRepository;
import com.shelfsense.repository.StockBatchRepository;
import com.shelfsense.repository.WasteRecordRepository;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVPrinter;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.StringWriter;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class CsvService {
    private final ProductRepository product;
    private final CategoryRepository category;
    private final StockBatchRepository stockBatch;
    private final SaleRepository sale;
    private final InventoryMovementRepository inventoryMovement;
    private final WasteRecordRepository wasteRecord;
    private final ProductService products;

    public CsvService(
            ProductRepository product,
            CategoryRepository category,
            StockBatchRepository stockBatch,
            SaleRepository sale,
            InventoryMovementRepository inventoryMovement,
            WasteRecordRepository wasteRecord,
            ProductService products) {
        this.product = product;
        this.category = category;
        this.stockBatch = stockBatch;
        this.sale = sale;
        this.inventoryMovement = inventoryMovement;
        this.wasteRecord = wasteRecord;
        this.products = products;
    }

    private static final String[] COLUMNS = {
        "sku",
        "barcode",
        "name",
        "brand",
        "category",
        "unit",
        "label",
        "price",
        "gst",
        "dailyDemand",
        "safetyStock",
        "leadDays",
        "orderingCost",
        "holdingCost",
        "fractional",
        "active"
    };

    public static String escape(String text) {
        return text.stripLeading().matches("(?s)^[=+@-].*")
                        || text.startsWith("\t")
                        || text.startsWith("\r")
                ? "'" + text
                : text;
    }

    private void row(CSVPrinter out, Object... values) throws IOException {
        for (Object v : values) out.print(v instanceof String s ? escape(s) : v);
        out.println();
    }

    @Transactional(readOnly = true)
    public String export(String type) throws IOException {
        var text = new StringWriter();
        try (var out = new CSVPrinter(text, CSVFormat.RFC4180)) {
            switch (type) {
                case "products" -> {
                    out.printRecord((Object[]) COLUMNS);
                    Map<Long, String> names = new HashMap<>();
                    category.findAll().forEach(c -> names.put(c.id, c.name));
                    for (var p : product.findAll())
                        row(
                                out,
                                p.sku,
                                p.barcode,
                                p.name,
                                p.brand,
                                names.get(p.categoryId),
                                p.unitType,
                                p.unitLabel,
                                p.sellingPrice,
                                p.gstRate,
                                p.avgDailyDemand,
                                p.safetyStock,
                                p.defaultLeadTimeDays,
                                p.orderingCost,
                                p.holdingCostPerUnit,
                                p.allowFractionalQty,
                                p.active);
                }
                case "batches" -> {
                    row(
                            out,
                            "id",
                            "productId",
                            "lot",
                            "supplierId",
                            "received",
                            "useBy",
                            "bestBefore",
                            "initial",
                            "available",
                            "cost");
                    for (var b : stockBatch.findAll())
                        row(
                                out,
                                b.id,
                                b.productId,
                                b.batchNumber,
                                b.supplierId,
                                b.receivedDate,
                                b.useByDate,
                                b.bestBeforeDate,
                                b.initialQuantity,
                                b.availableQuantity,
                                b.purchaseCost);
                }
                case "sales" -> {
                    row(
                            out,
                            "id",
                            "invoice",
                            "created",
                            "cashier",
                            "subtotal",
                            "discount",
                            "GST",
                            "billed",
                            "payment",
                            "status");
                    for (var s : sale.findAll())
                        row(
                                out,
                                s.id,
                                s.invoiceNumber,
                                s.createdAt,
                                s.cashierId,
                                s.subtotal,
                                s.discountAmount,
                                s.taxAmount,
                                s.totalAmount,
                                s.paymentMethod,
                                s.status);
                }
                case "movements" -> {
                    row(
                            out,
                            "date",
                            "productId",
                            "batchId",
                            "movement",
                            "change",
                            "balance",
                            "reference",
                            "id",
                            "reason",
                            "user");
                    for (var m : inventoryMovement.findAll())
                        row(
                                out,
                                m.createdAt,
                                m.productId,
                                m.batchId,
                                m.movementType,
                                m.quantityChange,
                                m.balanceAfter,
                                m.referenceType,
                                m.referenceId,
                                m.reason,
                                m.performedBy);
                }
                case "waste" -> {
                    row(
                            out,
                            "id",
                            "date",
                            "productId",
                            "batchId",
                            "qty",
                            "unitCost",
                            "loss",
                            "reason",
                            "notes",
                            "user");
                    for (var w : wasteRecord.findAll())
                        row(
                                out,
                                w.id,
                                w.createdAt,
                                w.productId,
                                w.batchId,
                                w.quantity,
                                w.unitCost,
                                w.totalLossValue,
                                w.wasteReason,
                                w.notes,
                                w.recordedBy);
                }
                default -> throw new ResourceNotFoundException("Unknown export.");
            }
        }
        return text.toString();
    }

    private boolean flag(String value) {
        require(
                "true".equalsIgnoreCase(value) || "false".equalsIgnoreCase(value),
                "Expected true or false.");
        return Boolean.parseBoolean(value);
    }

    public List<String> load(byte[] data, User actor) throws IOException {
        var format =
                CSVFormat.RFC4180
                        .builder()
                        .setHeader()
                        .setSkipHeaderRecord(true)
                        .setTrim(true)
                        .get();
        var results = new ArrayList<String>();
        try (var parser =
                CSVParser.parse(
                        new String(data, java.nio.charset.StandardCharsets.UTF_8)
                                .replaceFirst("^\uFEFF", ""),
                        format)) {
            require(
                    parser.getHeaderNames().equals(List.of(COLUMNS)),
                    "Use the exact column headers from Products CSV.");
            var records = parser.getRecords();
            require(
                    !records.isEmpty() && records.size() <= 1000,
                    "Import 1 to 1,000 products per file.");
            for (var r : records) {
                String prefix = "Row " + (r.getRecordNumber() + 1) + " · ";
                try {
                    require(r.isConsistent(), "Check the column count.");
                    var c =
                            category.findByNameIgnoreCase(r.get("category"))
                                    .orElseThrow(
                                            () -> new BusinessRuleException("Unknown category."));
                    var p =
                            products.save(
                                    new ProductForm(
                                            null,
                                            r.get(0),
                                            r.get(1),
                                            r.get(2),
                                            r.get(3),
                                            c.id,
                                            UnitType.valueOf(r.get(5)),
                                            r.get(6),
                                            new BigDecimal(r.get(7)),
                                            new BigDecimal(r.get(8)),
                                            new BigDecimal(r.get(9)),
                                            new BigDecimal(r.get(10)),
                                            Integer.parseInt(r.get(11)),
                                            new BigDecimal(r.get(12)),
                                            new BigDecimal(r.get(13)),
                                            flag(r.get(14)),
                                            flag(r.get(15))),
                                    actor);
                    results.add(prefix + "Added " + p.sku);
                } catch (BusinessRuleException e) {
                    results.add(prefix + e.getMessage());
                } catch (IllegalArgumentException
                        | org.springframework.dao.DataIntegrityViolationException e) {
                    results.add(prefix + "Check unit, numbers and unique codes.");
                }
            }
        } catch (UncheckedIOException | IllegalArgumentException e) {
            throw new BusinessRuleException("Malformed CSV file.");
        }
        return results;
    }
}
