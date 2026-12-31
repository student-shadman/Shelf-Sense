package com.shelfsense.service;

import static com.shelfsense.util.Rules.*;

import com.shelfsense.entity.PurchaseOrder;
import com.shelfsense.entity.PurchaseOrderItem;
import com.shelfsense.entity.User;
import com.shelfsense.enums.PurchaseOrderStatus;
import com.shelfsense.repository.ProductRepository;
import com.shelfsense.repository.PurchaseOrderItemRepository;
import com.shelfsense.repository.PurchaseOrderRepository;
import com.shelfsense.repository.SupplierRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
public class PurchaseService {
    private final PurchaseOrderRepository purchaseOrder;
    private final PurchaseOrderItemRepository purchaseOrderItem;
    private final ProductRepository product;
    private final SupplierRepository supplier;
    private final InventoryService inventory;
    private final Clock clock;

    public PurchaseService(
            PurchaseOrderRepository purchaseOrder,
            PurchaseOrderItemRepository purchaseOrderItem,
            ProductRepository product,
            SupplierRepository supplier,
            InventoryService inventory,
            Clock clock) {
        this.purchaseOrder = purchaseOrder;
        this.purchaseOrderItem = purchaseOrderItem;
        this.product = product;
        this.supplier = supplier;
        this.inventory = inventory;
        this.clock = clock;
    }

    @Transactional
    public PurchaseOrder draft(
            Long supplierId,
            Long productId,
            BigDecimal qty,
            BigDecimal cost,
            LocalDate expected,
            String notes,
            User actor) {
        var s = found(supplier.findById(supplierId));
        require(s.active, "This supplier is inactive.");
        var today = LocalDate.now(clock);
        var po =
                purchaseOrder.save(
                        new PurchaseOrder(
                                "PO-"
                                        + UUID.randomUUID()
                                                .toString()
                                                .substring(0, 12)
                                                .toUpperCase(Locale.ROOT),
                                supplierId,
                                today,
                                expected == null ? today.plusDays(s.leadTimeDays) : expected,
                                null,
                                PurchaseOrderStatus.DRAFT,
                                ZERO,
                                clean(notes),
                                actor.id,
                                clock.instant()));
        append(po, productId, qty, cost);
        return po;
    }

    @Transactional
    public void addLine(Long id, Long productId, BigDecimal qty, BigDecimal cost) {
        append(found(purchaseOrder.lockById(id)), productId, qty, cost);
    }

    private void append(PurchaseOrder po, Long productId, BigDecimal qty, BigDecimal cost) {
        require(po.status == PurchaseOrderStatus.DRAFT, "Only drafts can be edited.");
        var p = found(product.findById(productId));
        require(p.active, "This product is inactive.");
        var total = money(quantity(p, qty).multiply(decimal(cost, 2)));
        purchaseOrderItem.save(
                new PurchaseOrderItem(po.id, p.id, qty, cost, null, null, null, total));
        po.totalAmount = po.totalAmount.add(total);
    }

    @Transactional
    public void change(Long id, boolean cancel) {
        var po = found(purchaseOrder.lockById(id));
        require(
                po.status == PurchaseOrderStatus.DRAFT
                        || (cancel && po.status == PurchaseOrderStatus.ORDERED),
                "Invalid order transition.");
        po.status = cancel ? PurchaseOrderStatus.CANCELLED : PurchaseOrderStatus.ORDERED;
    }

    public record Receipt(String batch, LocalDate useBy, LocalDate bestBefore) {}

    @Transactional
    public void receive(Long id, Map<Long, Receipt> receipts, User actor) {
        var po = found(purchaseOrder.lockById(id));
        require(po.status == PurchaseOrderStatus.ORDERED, "Only ordered stock can be received.");
        po.receivedDate = LocalDate.now(clock);
        for (var line : purchaseOrderItem.findByPurchaseOrderId(id)) {
            var input = receipts.get(line.id);
            require(input != null, "Enter a lot for every order line.");
            line.batchNumber = required(input.batch);
            line.useByDate = input.useBy;
            line.bestBeforeDate = input.bestBefore;
            inventory.receive(
                    line.productId,
                    po.supplierId,
                    line.batchNumber,
                    po.receivedDate,
                    line.useByDate,
                    line.bestBeforeDate,
                    line.quantity,
                    line.unitCost,
                    id,
                    actor);
        }
        po.status = PurchaseOrderStatus.RECEIVED;
    }
}
