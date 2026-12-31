package com.shelfsense.controller.web;

import static com.shelfsense.util.Rules.*;

import com.shelfsense.entity.InventoryMovement;
import com.shelfsense.entity.Product;
import com.shelfsense.entity.SaleItemBatchAllocation;
import com.shelfsense.entity.Supplier;
import com.shelfsense.entity.User;
import com.shelfsense.enums.ExpiryStatus;
import com.shelfsense.enums.MovementType;
import com.shelfsense.enums.PaymentMethod;
import com.shelfsense.enums.Role;
import com.shelfsense.enums.UnitType;
import com.shelfsense.enums.WasteReason;
import com.shelfsense.repository.AuditLogRepository;
import com.shelfsense.repository.InventoryMovementRepository;
import com.shelfsense.repository.PurchaseOrderItemRepository;
import com.shelfsense.repository.PurchaseOrderRepository;
import com.shelfsense.repository.SaleItemBatchAllocationRepository;
import com.shelfsense.repository.SaleItemRepository;
import com.shelfsense.repository.SaleRepository;
import com.shelfsense.repository.SalesReturnRepository;
import com.shelfsense.repository.SupplierRepository;
import com.shelfsense.repository.UserRepository;
import com.shelfsense.repository.WasteRecordRepository;
import com.shelfsense.service.AuthService;
import com.shelfsense.service.DashboardService;
import com.shelfsense.service.ExpiryAndWasteService;
import com.shelfsense.service.ReportService;
import com.shelfsense.service.RestockingService;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;

import java.math.BigDecimal;
import java.security.Principal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Controller
public class StoreController {
    private final AuthService auth;
    private final RestockingService restock;
    private final DashboardService dashboard;
    private final ReportService reports;
    private final ExpiryAndWasteService expiry;
    private final SupplierRepository supplier;
    private final PurchaseOrderRepository purchaseOrder;
    private final PurchaseOrderItemRepository purchaseOrderItem;
    private final SaleRepository sale;
    private final SaleItemRepository saleItem;
    private final SaleItemBatchAllocationRepository saleItemBatchAllocation;
    private final SalesReturnRepository salesReturn;
    private final UserRepository user;
    private final InventoryMovementRepository inventoryMovement;
    private final WasteRecordRepository wasteRecord;
    private final AuditLogRepository auditLog;
    private final Clock clock;

    public StoreController(
            AuthService auth,
            RestockingService restock,
            DashboardService dashboard,
            ReportService reports,
            ExpiryAndWasteService expiry,
            SupplierRepository supplier,
            PurchaseOrderRepository purchaseOrder,
            PurchaseOrderItemRepository purchaseOrderItem,
            SaleRepository sale,
            SaleItemRepository saleItem,
            SaleItemBatchAllocationRepository saleItemBatchAllocation,
            SalesReturnRepository salesReturn,
            UserRepository user,
            InventoryMovementRepository inventoryMovement,
            WasteRecordRepository wasteRecord,
            AuditLogRepository auditLog,
            Clock clock) {
        this.auth = auth;
        this.restock = restock;
        this.dashboard = dashboard;
        this.reports = reports;
        this.expiry = expiry;
        this.supplier = supplier;
        this.purchaseOrder = purchaseOrder;
        this.purchaseOrderItem = purchaseOrderItem;
        this.sale = sale;
        this.saleItem = saleItem;
        this.saleItemBatchAllocation = saleItemBatchAllocation;
        this.salesReturn = salesReturn;
        this.user = user;
        this.inventoryMovement = inventoryMovement;
        this.wasteRecord = wasteRecord;
        this.auditLog = auditLog;
        this.clock = clock;
    }

    private String page(String title, String template, Model m) {
        m.addAttribute("title", title);
        m.addAttribute("screen", template);
        return "shell";
    }

    @ModelAttribute
    void common(Principal principal, Model m, HttpServletRequest req) {
        var me = auth.current(principal.getName());
        boolean manager = me.role == Role.OWNER || me.role == Role.MANAGER;
        var catalog = restock.catalog();
        m.addAttribute("me", me);
        m.addAttribute("manage", manager);
        m.addAttribute("stock", manager || me.role == Role.INVENTORY_STAFF);
        m.addAttribute("till", manager || me.role == Role.CASHIER);
        m.addAttribute("owner", me.role == Role.OWNER);
        m.addAttribute("catalog", catalog);
        m.addAttribute("today", LocalDate.now(clock));
        m.addAttribute("path", req.getRequestURI());
        m.addAttribute("units", UnitType.values());
        m.addAttribute("states", ExpiryStatus.values());
        m.addAttribute("reasons", WasteReason.values());
        m.addAttribute("payments", PaymentMethod.values());
        m.addAttribute("zone", clock.getZone());
    }

    @GetMapping("/")
    public String home(
            Model m,
            @ModelAttribute("me") User me,
            @ModelAttribute("catalog") RestockingService.Catalog catalog) {
        if (me.role == Role.CASHIER) return "redirect:/pos";
        if (me.role == Role.INVENTORY_STAFF) return "redirect:/inventory/batches";
        dashboard.populate(m, catalog);
        return page("Dashboard", "dashboard", m);
    }

    @GetMapping("/products")
    public String products(Model m) {
        return page("Products", "products", m);
    }

    @GetMapping({"/products/new", "/products/{id}/edit"})
    public String product(Model m, @PathVariable(required = false) Long id) {
        if (id != null) m.addAttribute("item", findProduct(m, id));
        return page(id == null ? "New product" : "Edit product", "product-form", m);
    }

    private Product findProduct(Model m, Long id) {
        var catalog = (RestockingService.Catalog) m.getAttribute("catalog");
        return found(Optional.ofNullable(catalog.products().get(id)));
    }

    @GetMapping("/categories")
    public String categories(Model m) {
        return page("Categories", "categories", m);
    }

    @GetMapping({"/inventory/batches", "/products/{id:[0-9]+}"})
    public String batches(Model m, @PathVariable(required = false) Long id) {
        m.addAttribute("vendors", supplier.findAll());
        m.addAttribute("only", id);
        return page(id == null ? "Stock batches" : findProduct(m, id).name, "batches", m);
    }

    @GetMapping("/expiry")
    public String expiry(Model m) {
        var waste = wasteRecord.findAll(org.springframework.data.domain.Sort.by("id").descending());
        m.addAttribute("waste", waste);
        m.addAttribute(
                "loss", waste.stream().map(w -> w.totalLossValue).reduce(ZERO, BigDecimal::add));
        return page("Expiry & waste", "expiry", m);
    }

    @GetMapping("/inventory/movements")
    public String movements(Model m) {
        var entries = inventoryMovement.findAll();
        entries.sort(
                Comparator.comparing(InventoryMovement::getCreatedAt)
                        .thenComparing(InventoryMovement::getId)
                        .reversed());
        m.addAttribute("entries", entries);
        m.addAttribute("types", MovementType.values());
        names(m);
        return page("Stock movements", "movements", m);
    }

    private void names(Model m) {
        Map<Long, String> people = new HashMap<>(), batches = new HashMap<>();
        user.findAll().forEach(u -> people.put(u.id, u.fullName));
        var catalog = (RestockingService.Catalog) m.getAttribute("catalog");
        catalog.lots().forEach(l -> batches.put(l.batch().id, l.batch().batchNumber));
        m.addAttribute("people", people);
        m.addAttribute("batchNames", batches);
    }

    @GetMapping("/restocking")
    public String restock(Model m) {
        return page("Smart restocking", "restocking", m);
    }

    @GetMapping("/pos")
    public String pos(Model m) {
        return page("Point of sale", "pos", m);
    }

    @GetMapping("/sales")
    public String sales(Model m) {
        m.addAttribute(
                "sales",
                sale.findAll(org.springframework.data.domain.Sort.by("createdAt").descending()));
        names(m);
        return page("Sales history", "sales", m);
    }

    @GetMapping("/sales/{id}/invoice")
    public String invoice(@PathVariable Long id, Model m) {
        var bill = found(sale.findById(id));
        var lines = saleItem.findBySaleIdOrderById(id);
        Map<Long, List<SaleItemBatchAllocation>> allocations = new HashMap<>();
        lines.forEach(
                l ->
                        allocations.put(
                                l.id, saleItemBatchAllocation.findBySaleItemIdOrderById(l.id)));
        m.addAttribute("bill", bill);
        m.addAttribute("lines", lines);
        m.addAttribute("allocations", allocations);
        m.addAttribute("refunds", salesReturn.findBySaleId(id));
        names(m);
        return page("Invoice", "invoice", m);
    }

    @GetMapping({"/suppliers", "/suppliers/compare"})
    public String suppliers(Model m, HttpServletRequest req) {
        m.addAttribute("vendors", supplier.findAll());
        return req.getRequestURI().endsWith("compare")
                ? page("Compare offers", "compare", m)
                : page("Suppliers", "suppliers", m);
    }

    @GetMapping("/purchases")
    public String orders(Model m) {
        Map<Long, Supplier> vendors = new LinkedHashMap<>();
        supplier.findAll().forEach(s -> vendors.put(s.id, s));
        m.addAttribute("vendors", vendors);
        m.addAttribute(
                "orders",
                purchaseOrder.findAll(org.springframework.data.domain.Sort.by("id").descending()));
        m.addAttribute(
                "items",
                purchaseOrderItem.findAll().stream()
                        .collect(java.util.stream.Collectors.groupingBy(i -> i.purchaseOrderId)));
        return page("Purchase orders", "purchases", m);
    }

    @GetMapping("/reports")
    public String reports(Model m) {
        m.addAttribute(
                "report", reports.build((RestockingService.Catalog) m.getAttribute("catalog")));
        return page("Analytics & reports", "reports", m);
    }

    @GetMapping("/settings")
    public String settings(Model m) {
        m.addAttribute("policy", expiry.policy());
        m.addAttribute("users", user.findAll());
        m.addAttribute("roles", Role.values());
        return page("Settings", "settings", m);
    }

    @GetMapping("/audit")
    public String audit(Model m) {
        m.addAttribute("events", auditLog.findTop300ByOrderByIdDesc());
        return page("Audit log", "audit", m);
    }
}
