package com.shelfsense.repository;

import com.shelfsense.entity.StockBatch;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface StockBatchRepository extends JpaRepository<StockBatch, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select x from StockBatch x where x.id = :id")
    Optional<StockBatch> lockById(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query(
            "select b from StockBatch b where b.productId = :productId and b.availableQuantity > 0"
                + " order by b.id")
    List<StockBatch> lockAvailable(Long productId);

    List<StockBatch> findByProductId(Long productId);
}
