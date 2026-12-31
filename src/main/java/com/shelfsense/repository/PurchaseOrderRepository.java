package com.shelfsense.repository;

import com.shelfsense.entity.PurchaseOrder;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface PurchaseOrderRepository extends JpaRepository<PurchaseOrder, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select x from PurchaseOrder x where x.id = :id")
    Optional<PurchaseOrder> lockById(Long id);
}
