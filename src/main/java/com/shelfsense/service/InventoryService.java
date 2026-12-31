package com.shelfsense.service;

import static com.shelfsense.util.Rules.*;

import com.shelfsense.entity.InventoryMovement;
import com.shelfsense.entity.StockBatch;
import com.shelfsense.entity.User;
import com.shelfsense.enums.MovementType;
import com.shelfsense.repository.InventoryMovementRepository;
import com.shelfsense.repository.ProductRepository;
import com.shelfsense.repository.StockBatchRepository;
import com.shelfsense.repository.SupplierRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;

@Service
public class InventoryService {
    private final StockBatchRepository stockBatch;
    private final ProductRepository product;
    private final SupplierRepository supplier;
    private final InventoryMovementRepository inventoryMovement;
    private final AuditService audit;
    private final Clock clock;

    public InventoryService(
            StockBatchRepository stockBatch,
            ProductRepository product,
            SupplierRepository supplier,
            InventoryMovementRepository inventoryMovement,
            AuditService audit,
            Clock clock) {
        this.stockBatch = stockBatch;
        this.product = product;
        this.supplier = supplier;
        this.inventoryMovement = inventoryMovement;
        this.audit = audit;
        this.clock = clock;
    }

    @Transactional
    public StockBatch receive(
            Long productId,
            Long supplierId,
            String number,
            LocalDate received,
            LocalDate useBy,
            LocalDate best,
            BigDecimal qty,
            BigDecimal cost,
            Long poId,
            User actor) {
        var p = found(product.findById(productId));
        if (supplierId != null) found(supplier.findById(supplierId));
        require(
                p.active && !received.isAfter(LocalDate.now(clock)),
                "Choose an active product and a receipt date up to today.");
        var batch =
                stockBatch.save(
                        new StockBatch(
                                p.id,
                                supplierId,
                                required(number),
                                received,
                                useBy,
                                best,
                                quantity(p, qty),
                                ZERO,
                                decimal(cost, 2),
                                clock.instant()));
        move(
                batch,
                qty,
                MovementType.PURCHASE_IN,
                poId == null ? "Batch" : "Purchase",
                poId == null ? batch.id : poId,
                poId == null ? "Opening stock" : "Order received",
                actor,
                received.isBefore(LocalDate.now(clock))
                        ? received.atTime(8, 0).atZone(clock.getZone()).toInstant()
                        : clock.instant());
        return batch;
    }

    @Transactional
    public void adjust(Long id, BigDecimal counted, String reason, User actor) {
        var batch = found(stockBatch.lockById(id));
        var delta = decimal(counted, 3).subtract(batch.availableQuantity);
        require(delta.signum() != 0, "The counted amount already matches the balance.");
        quantity(found(product.findById(batch.productId)), delta.abs());
        move(
                batch,
                delta,
                delta.signum() > 0 ? MovementType.ADJUSTMENT_IN : MovementType.ADJUSTMENT_OUT,
                "Batch",
                id,
                required(reason),
                actor,
                clock.instant());
        audit.log(actor.email, "STOCK_ADJUSTED", "Batch", id, reason);
    }

    // Only called inside the transaction that created or locked this batch.
    void move(
            StockBatch batch,
            BigDecimal change,
            MovementType type,
            String ref,
            Long refId,
            String reason,
            User actor,
            Instant when) {
        var balance = batch.availableQuantity.add(change);
        require(balance.signum() >= 0, "Stock would become negative.");
        batch.availableQuantity = decimal(balance, 3);
        inventoryMovement.save(
                new InventoryMovement(
                        batch.productId,
                        batch.id,
                        type,
                        change,
                        balance,
                        ref,
                        refId,
                        reason,
                        actor.id,
                        when));
    }
}
