package com.shelfsense.repository;

import com.shelfsense.entity.InventoryMovement;
import com.shelfsense.enums.MovementType;

import java.util.List;

public interface InventoryMovementRepository
        extends org.springframework.data.repository.Repository<InventoryMovement, Long> {
    InventoryMovement save(InventoryMovement entry);

    List<InventoryMovement> findAll();

    List<InventoryMovement> findTop10ByOrderByCreatedAtDescIdDesc();

    List<InventoryMovement> findByMovementTypeAndCreatedAtGreaterThanEqual(
            MovementType type, java.time.Instant since);
}
