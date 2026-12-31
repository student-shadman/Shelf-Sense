package com.shelfsense.repository;

import com.shelfsense.entity.SaleItemBatchAllocation;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SaleItemBatchAllocationRepository
        extends JpaRepository<SaleItemBatchAllocation, Long> {
    List<SaleItemBatchAllocation> findBySaleItemIdOrderById(Long saleItemId);
}
