package com.shelfsense.service;

import static com.shelfsense.util.Rules.*;

import com.shelfsense.repository.InventoryMovementRepository;

import org.springframework.stereotype.Service;

@Service
public class DashboardService {
    private final InventoryMovementRepository inventoryMovement;
    private final ReportService report;

    public DashboardService(InventoryMovementRepository inventoryMovement, ReportService report) {
        this.inventoryMovement = inventoryMovement;
        this.report = report;
    }

    public void populate(org.springframework.ui.Model model, RestockingService.Catalog catalog) {
        model.addAttribute("report", report.build(catalog));
        model.addAttribute(
                "urgent",
                catalog.lots().stream()
                        .filter(
                                l ->
                                        l.batch().availableQuantity.signum() > 0
                                                && l.status().level().ordinal() <= 1)
                        .limit(4)
                        .toList());
        model.addAttribute(
                "low",
                catalog.rows().stream().filter(RestockingService.Row::low).limit(4).toList());
        model.addAttribute("recent", inventoryMovement.findTop10ByOrderByCreatedAtDescIdDesc());
    }
}
