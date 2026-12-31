package com.shelfsense.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;

@Entity
@Table(name = "sale_item_batch_allocations")
public class SaleItemBatchAllocation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    public Long saleItemId;
    public Long batchId;

    @Column(precision = 12, scale = 3)
    public BigDecimal allocatedQuantity;

    @Column(precision = 12, scale = 3)
    public BigDecimal returnedQuantity;

    @Column(precision = 12, scale = 2)
    public BigDecimal unitCostSnapshot;

    protected SaleItemBatchAllocation() {}

    public SaleItemBatchAllocation(
            Long saleItemId,
            Long batchId,
            BigDecimal allocatedQuantity,
            BigDecimal returnedQuantity,
            BigDecimal unitCostSnapshot) {
        this.saleItemId = saleItemId;
        this.batchId = batchId;
        this.allocatedQuantity = allocatedQuantity;
        this.returnedQuantity = returnedQuantity;
        this.unitCostSnapshot = unitCostSnapshot;
    }

    public Long getId() {
        return id;
    }

    public Long getSaleItemId() {
        return saleItemId;
    }

    public Long getBatchId() {
        return batchId;
    }

    public BigDecimal getAllocatedQuantity() {
        return allocatedQuantity;
    }

    public BigDecimal getReturnedQuantity() {
        return returnedQuantity;
    }

    public BigDecimal getUnitCostSnapshot() {
        return unitCostSnapshot;
    }
}
