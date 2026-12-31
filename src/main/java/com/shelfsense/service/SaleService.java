package com.shelfsense.service;

import static com.shelfsense.util.Rules.*;

import com.shelfsense.dto.Checkout;
import com.shelfsense.entity.Sale;
import com.shelfsense.entity.SaleItem;
import com.shelfsense.entity.SaleItemBatchAllocation;
import com.shelfsense.entity.SalesReturn;
import com.shelfsense.entity.SalesReturnItem;
import com.shelfsense.entity.StockBatch;
import com.shelfsense.entity.User;
import com.shelfsense.enums.MovementType;
import com.shelfsense.enums.SaleStatus;
import com.shelfsense.enums.WasteReason;
import com.shelfsense.exception.ExpiredBatchException;
import com.shelfsense.exception.InsufficientStockException;
import com.shelfsense.repository.ProductRepository;
import com.shelfsense.repository.SaleItemBatchAllocationRepository;
import com.shelfsense.repository.SaleItemRepository;
import com.shelfsense.repository.SaleRepository;
import com.shelfsense.repository.SalesReturnItemRepository;
import com.shelfsense.repository.SalesReturnRepository;
import com.shelfsense.repository.StockBatchRepository;
import com.shelfsense.util.InvoiceNumberGenerator;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

@Service
public class SaleService {
    private final ProductRepository product;
    private final StockBatchRepository stockBatch;
    private final SaleRepository sale;
    private final SaleItemRepository saleItem;
    private final SaleItemBatchAllocationRepository saleItemBatchAllocation;
    private final SalesReturnRepository salesReturn;
    private final SalesReturnItemRepository salesReturnItem;
    private final FefoAllocationService fefo;
    private final InventoryService inventory;
    private final ExpiryAndWasteService expiry;
    private final InvoiceNumberGenerator generator;
    private final Clock clock;

    public SaleService(
            ProductRepository product,
            StockBatchRepository stockBatch,
            SaleRepository sale,
            SaleItemRepository saleItem,
            SaleItemBatchAllocationRepository saleItemBatchAllocation,
            SalesReturnRepository salesReturn,
            SalesReturnItemRepository salesReturnItem,
            FefoAllocationService fefo,
            InventoryService inventory,
            ExpiryAndWasteService expiry,
            InvoiceNumberGenerator generator,
            Clock clock) {
        this.product = product;
        this.stockBatch = stockBatch;
        this.sale = sale;
        this.saleItem = saleItem;
        this.saleItemBatchAllocation = saleItemBatchAllocation;
        this.salesReturn = salesReturn;
        this.salesReturnItem = salesReturnItem;
        this.fefo = fefo;
        this.inventory = inventory;
        this.expiry = expiry;
        this.generator = generator;
        this.clock = clock;
    }

    public record Allocation(
            Long batchId, String number, BigDecimal qty, LocalDate expiry, boolean warning) {}

    public record Line(
            Long productId,
            String name,
            BigDecimal qty,
            BigDecimal unitPrice,
            BigDecimal rate,
            BigDecimal subtotal,
            BigDecimal tax,
            List<Allocation> allocations) {}

    public record Quote(
            List<Line> lines,
            BigDecimal subtotal,
            BigDecimal tax,
            BigDecimal total,
            boolean warning) {}

    @Transactional(readOnly = true)
    public Quote preview(Checkout request) {
        return quote(request, new HashMap<>(), false, LocalDate.now(clock));
    }

    private Quote quote(
            Checkout request, Map<Long, StockBatch> locked, boolean commit, LocalDate today) {
        var policy = expiry.policy();
        var lines = new ArrayList<Line>();
        var quantities = new TreeMap<Long, BigDecimal>();
        for (var line : request.lines())
            quantities.merge(line.productId(), line.qty(), BigDecimal::add);
        require(!quantities.isEmpty(), "Your cart is empty.");
        BigDecimal subtotal = ZERO, tax = ZERO;
        boolean warning = false;
        // All checkouts lock products and batches in the same order, independent of cart order.
        for (var item : quantities.entrySet()) {
            Long id = item.getKey();
            var p = found(commit ? product.lockById(id) : product.findById(id));
            require(p.active, "This product is inactive.");
            var qty = quantity(p, item.getValue());
            var batches = commit ? stockBatch.lockAvailable(id) : stockBatch.findByProductId(id);
            var picks = new ArrayList<Allocation>();
            try {
                for (var pick :
                        fefo.allocate(batches, qty, today, policy.allowBestBeforeSaleWithWarning)) {
                    var b = pick.batch();
                    locked.put(b.id, b);
                    warning |= pick.pastBestBefore();
                    picks.add(
                            new Allocation(
                                    b.id,
                                    b.batchNumber,
                                    pick.quantity(),
                                    FefoAllocationService.effective(b),
                                    pick.pastBestBefore()));
                }
            } catch (InsufficientStockException e) {
                throw new InsufficientStockException(p.name + " • " + e.getMessage());
            }
            var base = money(qty.multiply(p.sellingPrice));
            var gst = money(base.multiply(p.gstRate).movePointLeft(2));
            lines.add(new Line(id, p.name, qty, p.sellingPrice, p.gstRate, base, gst, picks));
            subtotal = subtotal.add(base);
            tax = tax.add(gst);
        }
        var total = subtotal.add(tax).subtract(decimal(request.discount(), 2));
        require(total.signum() >= 0, "Discount exceeds the bill.");
        return new Quote(lines, subtotal, tax, total, warning);
    }

    @Transactional
    public Sale checkout(Checkout request, User actor) {
        return checkoutAt(request, actor, clock.instant());
    }

    @Transactional
    public Sale checkoutAt(Checkout request, User actor, Instant when) {
        var day = LocalDate.ofInstant(when, clock.getZone());
        Map<Long, StockBatch> locked = new HashMap<>();
        var quote = quote(request, locked, true, day);
        require(
                !quote.warning || request.acceptBestBefore(),
                "Acknowledge the past Best Before warning to continue.");
        var bill =
                sale.save(
                        new Sale(
                                generator.next(day),
                                actor.id,
                                clean(request.customer()),
                                clean(request.phone()),
                                quote.subtotal,
                                request.discount(),
                                quote.tax,
                                quote.total,
                                request.payment(),
                                SaleStatus.COMPLETED,
                                when));
        for (var line : quote.lines) {
            var saved =
                    saleItem.save(
                            new SaleItem(
                                    bill.id,
                                    line.productId,
                                    line.name,
                                    line.qty,
                                    line.unitPrice,
                                    line.rate,
                                    line.tax,
                                    line.subtotal.add(line.tax),
                                    ZERO));
            for (var allocation : line.allocations) {
                var b = locked.get(allocation.batchId);
                saleItemBatchAllocation.save(
                        new SaleItemBatchAllocation(
                                saved.id, b.id, allocation.qty, ZERO, b.purchaseCost));
                inventory.move(
                        b,
                        allocation.qty.negate(),
                        MovementType.SALE_OUT,
                        "Invoice",
                        bill.id,
                        allocation.warning ? "Past Best Before accepted" : bill.invoiceNumber,
                        actor,
                        when);
            }
        }
        return bill;
    }

    @Transactional
    public SalesReturn returnGoods(
            Long saleId,
            Long allocationId,
            BigDecimal qty,
            boolean restock,
            String reason,
            User actor) {
        var bill = found(sale.lockById(saleId));
        var allocation = found(saleItemBatchAllocation.findById(allocationId));
        var line = found(saleItem.findById(allocation.saleItemId));
        require(line.saleId.equals(saleId), "Allocation does not belong to this invoice.");
        var batch = found(stockBatch.lockById(allocation.batchId));
        quantity(found(product.findById(line.productId)), qty);
        require(
                qty.add(allocation.returnedQuantity).compareTo(allocation.allocatedQuantity) <= 0,
                "Return exceeds sold quantity.");
        if (restock
                && !FefoAllocationService.eligible(
                        batch,
                        LocalDate.now(clock),
                        expiry.policy().allowBestBeforeSaleWithWarning))
            throw new ExpiredBatchException("This batch is blocked. Record the return as waste.");
        allocation.returnedQuantity = allocation.returnedQuantity.add(qty);
        line.returnedQuantity = line.returnedQuantity.add(qty);
        var lines = saleItem.findBySaleIdOrderById(saleId);
        boolean complete =
                lines.stream().allMatch(i -> i.quantity.compareTo(i.returnedQuantity) == 0);
        bill.status = complete ? SaleStatus.RETURNED : SaleStatus.PARTIALLY_RETURNED;
        // Cumulative proration avoids losing or creating paise on repeated partial refunds.
        BigDecimal returned =
                lines.stream()
                        .map(
                                i ->
                                        i.lineTotal
                                                .multiply(i.returnedQuantity)
                                                .divide(i.quantity, 12, RoundingMode.HALF_UP))
                        .reduce(ZERO, BigDecimal::add);
        var paid =
                salesReturn.findBySaleId(saleId).stream()
                        .map(r -> r.refundAmount)
                        .reduce(ZERO, BigDecimal::add);
        var gross = bill.subtotal.add(bill.taxAmount);
        var target =
                complete || gross.signum() == 0
                        ? bill.totalAmount
                        : returned.multiply(bill.totalAmount)
                                .divide(gross, 2, RoundingMode.HALF_UP);
        var refund =
                salesReturn.save(
                        new SalesReturn(
                                "RT-" + UUID.randomUUID(),
                                saleId,
                                actor.id,
                                required(reason),
                                target.subtract(paid),
                                clock.instant()));
        salesReturnItem.save(new SalesReturnItem(refund.id, line.id, batch.id, qty, restock));
        inventory.move(
                batch,
                qty,
                MovementType.RETURN_IN,
                "Invoice",
                saleId,
                reason,
                actor,
                clock.instant());
        if (!restock) expiry.record(batch, qty, WasteReason.DAMAGED, reason, actor);
        return refund;
    }
}
