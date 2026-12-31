package com.shelfsense;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.shelfsense.dto.Checkout;
import com.shelfsense.dto.ProductForm;
import com.shelfsense.entity.Category;
import com.shelfsense.entity.Product;
import com.shelfsense.entity.Sale;
import com.shelfsense.entity.SaleItemBatchAllocation;
import com.shelfsense.entity.StockBatch;
import com.shelfsense.entity.Supplier;
import com.shelfsense.entity.User;
import com.shelfsense.enums.PaymentMethod;
import com.shelfsense.enums.PurchaseOrderStatus;
import com.shelfsense.enums.Role;
import com.shelfsense.enums.SaleStatus;
import com.shelfsense.enums.UnitType;
import com.shelfsense.enums.WasteReason;
import com.shelfsense.exception.BusinessRuleException;
import com.shelfsense.exception.InsufficientStockException;
import com.shelfsense.repository.CategoryRepository;
import com.shelfsense.repository.PurchaseOrderItemRepository;
import com.shelfsense.repository.PurchaseOrderRepository;
import com.shelfsense.repository.SaleItemBatchAllocationRepository;
import com.shelfsense.repository.SaleItemRepository;
import com.shelfsense.repository.SaleRepository;
import com.shelfsense.repository.StockBatchRepository;
import com.shelfsense.repository.UserRepository;
import com.shelfsense.service.AuthService;
import com.shelfsense.service.CategoryService;
import com.shelfsense.service.CsvService;
import com.shelfsense.service.ExpiryAndWasteService;
import com.shelfsense.service.InventoryService;
import com.shelfsense.service.ProductService;
import com.shelfsense.service.PurchaseService;
import com.shelfsense.service.RestockingService;
import com.shelfsense.service.SaleService;
import com.shelfsense.service.SupplierComparisonService;
import com.shelfsense.service.SupplierService;
import com.shelfsense.util.BarcodeParser;
import com.shelfsense.util.UnitConverter;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class RetailIntegrationTest {
    static final LocalDate TODAY = LocalDate.of(2026, 4, 10);

    @TestConfiguration
    static class TestTime {
        @Bean
        @Primary
        Clock fixedClock() {
            return Clock.fixed(Instant.parse("2026-04-10T06:30:00Z"), ZoneId.of("Asia/Kolkata"));
        }
    }

    @Autowired AuthService auth;
    @Autowired UserRepository users;
    @Autowired ProductService products;
    @Autowired CategoryService categories;
    @Autowired CategoryRepository categoryRepo;
    @Autowired StockBatchRepository batches;
    @Autowired InventoryService inventory;
    @Autowired ExpiryAndWasteService expiry;
    @Autowired SaleService sales;
    @Autowired SaleRepository bills;
    @Autowired SaleItemRepository lines;
    @Autowired SaleItemBatchAllocationRepository allocations;
    @Autowired RestockingService restocking;
    @Autowired PurchaseService purchase;
    @Autowired PurchaseOrderRepository orders;
    @Autowired PurchaseOrderItemRepository orderItems;
    @Autowired SupplierService vendors;
    @Autowired SupplierComparisonService comparison;
    @Autowired CsvService csv;
    @Autowired JdbcTemplate jdbc;
    @Autowired MockMvc mvc;

    private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder
            memberForm(String email, String password) {
        return post("/settings/members")
                .param("fullName", "Test Cashier").param("email", email)
                .param("password", password).param("role", "CASHIER");
    }

    @Test
    void ownerCreatesCashierWithAuditAndValidation() throws Exception {
        var admin = user(owner.email).roles("OWNER");
        String email = "new.cashier@example.org";
        String password = unique();
        mvc.perform(get("/settings").with(admin))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("/settings/members")));
        mvc.perform(memberForm(email, password).with(admin)).andExpect(status().isForbidden());
        mvc.perform(memberForm(email, "short").with(admin).with(csrf()))
                .andExpect(flash().attributeExists("memberError"));
        assertThat(users.existsByEmail(email)).isFalse();
        mvc.perform(memberForm(email, password).with(admin).with(csrf()))
                .andExpect(redirectedUrl("/settings"));
        var account = auth.current(email);
        assertThat(account.role).isEqualTo(Role.CASHIER);
        assertThat(new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder()
                .matches(password, account.passwordHash)).isTrue();
        assertThat(jdbc.queryForObject(
                "select count(*) from audit_logs where action='ACCOUNT_CREATED' and entity_id=? and user_email=?",
                Integer.class, account.id, owner.email)).isOne();
        mvc.perform(memberForm(email.toUpperCase(java.util.Locale.ROOT), password).with(admin).with(csrf()))
                .andExpect(flash().attribute("memberError", "This email is already registered."));
        mvc.perform(post("/login").with(csrf()).param("username", email).param("password", password))
                .andExpect(redirectedUrl("/"));
    }

    @Test
    void nonOwnersCannotCreateMembers() throws Exception {
        for (Role role : List.of(Role.MANAGER, Role.CASHIER, Role.INVENTORY_STAFF)) {
            var staff = auth.create("Staff", unique()+"@example.org", unique(), role);
            mvc.perform(memberForm("blocked@example.org", unique())
                            .with(user(staff.email).roles(role.name())).with(csrf()))
                    .andExpect(status().isForbidden());
        }
        assertThat(users.existsByEmail("blocked@example.org")).isFalse();
    }

    User owner;
    Category category;

    static BigDecimal n(String text) {
        return new BigDecimal(text);
    }

    static String unique() {
        return UUID.randomUUID().toString();
    }

    @BeforeEach
    void setup() {
        owner =
                users.findByEmail("test@example.org")
                        .orElseGet(
                                () ->
                                        auth.create(
                                                "Tester",
                                                "test@example.org",
                                                "Owner@123",
                                                Role.OWNER));
        category =
                categoryRepo
                        .findByNameIgnoreCase("Staples")
                        .orElseGet(() -> categories.save(null, "Staples", null));
    }

    ProductForm form(String sku) {
        return new ProductForm(
                null,
                sku,
                null,
                "Rice",
                null,
                category.id,
                UnitType.KG,
                "kg",
                n("100"),
                n("5"),
                n("5"),
                n("10"),
                4,
                n("100"),
                n("5"),
                true,
                true);
    }

    Product item() {
        return products.save(form(unique()), owner);
    }

    StockBatch stock(Product p, String qty, int days) {
        return inventory.receive(
                p.id,
                null,
                unique(),
                TODAY,
                TODAY.plusDays(days),
                null,
                n(qty),
                n("72"),
                null,
                owner);
    }

    BigDecimal balance(StockBatch b) {
        return batches.findById(b.id).orElseThrow().availableQuantity;
    }

    Checkout cart(Product p, String qty) {
        return new Checkout(
                List.of(new Checkout.Line(p.id, n(qty))),
                n("0"),
                PaymentMethod.CASH,
                null,
                null,
                false);
    }

    SaleItemBatchAllocation allocation(Sale bill) {
        var line = lines.findBySaleIdOrderById(bill.id).get(0);
        return allocations.findBySaleItemIdOrderById(line.id).get(0);
    }

    int movements(StockBatch b, String type) {
        return jdbc.queryForObject(
                "select count(*) from inventory_movements where batch_id=? and movement_type=?",
                Integer.class,
                b.id,
                type);
    }

    Supplier vendor(String score, int lead) {
        return vendors.save(null, unique(), null, null, null, null, lead, n(score), true);
    }

    @Test
    void addProduct_persistsWithUniqueSku() {
        var p = item();
        assertThat(p.id).isNotNull();
        assertThatThrownBy(() -> products.save(form(p.sku.toLowerCase()), owner))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Duplicate SKU");
    }

    @Test
    void addStockBatch_increasesSellableStockAndLogsMovement() {
        var p = item();
        var b = stock(p, "1.250", 5);
        assertThat(
                        restocking.catalog().rows().stream()
                                .filter(r -> r.product().id.equals(p.id))
                                .findFirst()
                                .orElseThrow()
                                .sellable())
                .isEqualByComparingTo("1.250");
        assertThat(movements(b, "PURCHASE_IN")).isEqualTo(1);
    }

    @Test
    void receivePurchaseOrder_createsBatchesAndUpdatesStatus() {
        var p = item();
        var order = purchase.draft(vendor("4", 2).id, p.id, n("4"), n("50"), null, null, owner);
        purchase.change(order.id, false);
        Long line = orderItems.findByPurchaseOrderId(order.id).get(0).id;
        var receipt = Map.of(line, new PurchaseService.Receipt("LOT-1", TODAY.plusDays(8), null));
        purchase.receive(order.id, receipt, owner);
        assertThat(orders.findById(order.id).orElseThrow().status)
                .isEqualTo(PurchaseOrderStatus.RECEIVED);
        assertThatThrownBy(() -> purchase.receive(order.id, receipt, owner))
                .isInstanceOf(BusinessRuleException.class);
        assertThat(batches.findByProductId(p.id)).hasSize(1);
        assertThat(movements(batches.findByProductId(p.id).get(0), "PURCHASE_IN")).isOne();
    }

    @Test
    void completeSale_decreasesStockCreatesInvoiceAndLogsMovement() {
        var p = item();
        var b = stock(p, "5", 0);
        var bill = sales.checkout(cart(p, "1.250"), owner);
        assertThat(bill.invoiceNumber).matches("SS-20260410-[0-9]{4}");
        assertThat(bill.totalAmount).isEqualByComparingTo("131.25");
        assertThat(balance(b)).isEqualByComparingTo("3.750");
        assertThat(allocation(bill).unitCostSnapshot).isEqualByComparingTo("72");
        assertThat(movements(b, "SALE_OUT")).isOne();
    }

    @Test
    void sellMoreThanAvailable_rollsBackAndRejectsSale() {
        var p = item();
        var b = stock(p, "5", 3);
        var second = item();
        stock(second, "1", 2);
        long count = bills.count();
        var request =
                new Checkout(
                        List.of(
                                new Checkout.Line(p.id, n("2")),
                                new Checkout.Line(second.id, n("9"))),
                        n("0"),
                        PaymentMethod.UPI,
                        null,
                        null,
                        false);
        assertThatThrownBy(() -> sales.checkout(request, owner))
                .isInstanceOf(InsufficientStockException.class);
        assertThat(balance(b)).isEqualByComparingTo("5");
        assertThat(bills.count()).isEqualTo(count);
        assertThat(movements(b, "SALE_OUT")).isZero();
    }

    @Test
    void sellAcrossMultipleBatches_appliesFefoOrder() {
        var p = item();
        var c = stock(p, "15", 12);
        var b = stock(p, "20", 5);
        var a = stock(p, "10", 1);
        var bill = sales.checkout(cart(p, "12"), owner);
        assertThat(balance(a)).isZero();
        assertThat(balance(b)).isEqualByComparingTo("18");
        assertThat(balance(c)).isEqualByComparingTo("15");
        assertThat(allocations.findBySaleItemIdOrderById(allocation(bill).saleItemId))
                .extracting(x -> x.batchId)
                .containsExactly(a.id, b.id);
    }

    @Test
    void sellExpiredUseByBatch_isBlocked() {
        var p = item();
        var b = stock(p, "6", -1);
        assertThatThrownBy(() -> sales.checkout(cart(p, "1"), owner))
                .isInstanceOf(InsufficientStockException.class)
                .hasMessageContaining("6.000");
        assertThat(balance(b)).isEqualByComparingTo("6");
    }

    @Test
    void returnEligibleProduct_restoresBatchStockAndLogsReturn() {
        var p = item();
        var b = stock(p, "6", 2);
        var bill = sales.checkout(cart(p, "3"), owner);
        var a = allocation(bill);
        var refund = sales.returnGoods(bill.id, a.id, n("2"), true, "Unopened", owner);
        assertThat(balance(b)).isEqualByComparingTo("5");
        assertThat(refund.refundAmount).isEqualByComparingTo("210");
        assertThat(movements(b, "RETURN_IN")).isOne();
        assertThatThrownBy(() -> sales.returnGoods(bill.id, a.id, n("2"), true, "Again", owner))
                .isInstanceOf(BusinessRuleException.class);
        sales.returnGoods(bill.id, a.id, n("1"), false, "Damaged", owner);
        assertThat(balance(b)).isEqualByComparingTo("5");
        assertThat(movements(b, "WASTE_OUT")).isOne();
        assertThat(bills.findById(bill.id).orElseThrow().status).isEqualTo(SaleStatus.RETURNED);
    }

    @Test
    void stockBelowReorderPoint_generatesReorderAlert() {
        var p = item();
        stock(p, "30", 10);
        stock(p, "20", -2);
        vendors.offer(vendor("5", 4).id, p.id, n("5"), UnitType.KG, n("450"), 4, null);
        var row =
                restocking.catalog().rows().stream()
                        .filter(r -> r.product().id.equals(p.id))
                        .findFirst()
                        .orElseThrow();
        assertThat(row.rop()).isEqualByComparingTo("30");
        assertThat(row.low()).isTrue();
        assertThat(row.eoq()).isEqualByComparingTo("271");
        assertThat(restocking.draft(p.id, owner).totalAmount).isEqualByComparingTo(row.estimate());
        assertThat(RestockingService.eoq(n("5"), n("100"), n("0"))).isZero();
    }

    @Test
    void concurrentSales_neverDriveStockNegative() throws Exception {
        var p = item();
        var b = stock(p, "5", 1);
        var pool = Executors.newFixedThreadPool(4);
        var ready = new CountDownLatch(4);
        var start = new CountDownLatch(1);
        List<Future<Integer>> results = new ArrayList<>();
        try {
            for (int i = 0; i < 4; i++)
                results.add(
                        pool.submit(
                                () -> {
                                    ready.countDown();
                                    start.await();
                                    try {
                                        sales.checkout(cart(p, "2"), owner);
                                        return 2;
                                    } catch (InsufficientStockException expected) {
                                        return 0;
                                    }
                                }));
            assertThat(ready.await(10, TimeUnit.SECONDS)).isTrue();
            start.countDown();
            int sold = 0;
            for (var result : results) sold += result.get(30, TimeUnit.SECONDS);
            assertThat(sold).isEqualTo(4);
            assertThat(balance(b)).isEqualByComparingTo("1");
            assertThat(movements(b, "SALE_OUT")).isEqualTo(2);
        } finally {
            start.countDown();
            pool.shutdownNow();
        }
    }

    @Test
    void supplierComparison_normalizesPricePerBaseUnit() {
        var p = item();
        for (String[] values :
                List.of(
                        new String[] {"5", "500"},
                        new String[] {"10", "900"},
                        new String[] {"5", "475"}))
            vendors.offer(
                    vendor("4", 2).id, p.id, n(values[0]), UnitType.KG, n(values[1]), 2, null);
        var choices = comparison.compare().get(p.id);
        assertThat(choices.get(0).offer().normalizedUnitPrice).isEqualByComparingTo("90");
        assertThat(choices.get(0).lowest() && choices.get(0).best()).isTrue();
        assertThat(UnitConverter.normalize(n("50"), n("500"), UnitType.GRAM))
                .isEqualByComparingTo("100");
        assertThat(UnitConverter.normalize(n("45"), n("250"), UnitType.ML))
                .isEqualByComparingTo("180");
    }

    @Test
    void gs1BarcodeParser_extractsGtinBatchAndDates() {
        var scan = BarcodeParser.parse("(01)08901234561004(10)LOT-A(15)260429(17)260501");
        assertThat(scan)
                .isEqualTo(
                        new BarcodeParser.Scan(
                                "08901234561004",
                                "LOT-A",
                                LocalDate.of(2026, 4, 29),
                                LocalDate.of(2026, 5, 1)));
        assertThatThrownBy(() -> BarcodeParser.parse("(01)08901234561004(17)260231"))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void securityRbac_enforcesRoleRestrictions() throws Exception {
        var cashier = auth.register("Clerk", "clerk@example.org", "Cashier@123");
        assertThat(cashier.role).isEqualTo(Role.CASHIER);
        var principal = user(cashier.email).roles("CASHIER");
        mvc.perform(get("/settings"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
        for (String path : List.of("/settings", "/suppliers", "/audit", "/reports"))
            mvc.perform(get(path).with(principal)).andExpect(status().isForbidden());
        mvc.perform(post("/purchases").with(principal).with(csrf()))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/checkout").with(principal)).andExpect(status().isForbidden());
        mvc.perform(get("/pos").with(principal)).andExpect(status().isOk());
    }

    @Test
    void pastBestBefore_requiresAcknowledgement_andCanBeBlocked() {
        var p = item();
        inventory.receive(
                p.id, null, "BEST", TODAY, null, TODAY.minusDays(1), n("10"), n("50"), null, owner);
        var request = cart(p, "1");
        assertThat(sales.preview(request).warning()).isTrue();
        assertThatThrownBy(() -> sales.checkout(request, owner))
                .isInstanceOf(BusinessRuleException.class);
        sales.checkout(
                new Checkout(
                        request.lines(), request.discount(), request.payment(), null, null, true),
                owner);
        try {
            expiry.configure(3, 7, 15, false, owner);
            assertThatThrownBy(() -> sales.preview(request))
                    .isInstanceOf(InsufficientStockException.class);
        } finally {
            expiry.configure(3, 7, 15, true, owner);
        }
    }

    @Test
    void wasteAndAdjustments_reconcileAndRollback() {
        var b = stock(item(), "10", -1);
        inventory.adjust(b.id, n("8"), "Counted", owner);
        assertThatThrownBy(() -> expiry.writeOff(b.id, n("9"), WasteReason.DAMAGED, null, owner))
                .isInstanceOf(BusinessRuleException.class);
        assertThat(
                        jdbc.queryForObject(
                                "select count(*) from waste_records where batch_id=?",
                                Integer.class,
                                b.id))
                .isZero();
        var waste = expiry.writeOff(b.id, n("8"), WasteReason.EXPIRED_USE_BY, null, owner);
        assertThat(waste.totalLossValue).isEqualByComparingTo("576");
        assertThat(balance(b)).isZero();
        assertThat(movements(b, "EXPIRED_OUT")).isOne();
        assertThat(
                        jdbc.queryForObject(
                                "select sum(quantity_change) from inventory_movements where"
                                    + " batch_id=?",
                                BigDecimal.class,
                                b.id))
                .isZero();
    }

    @Test
    void webForms_andCheckoutApi_completeRoundTrip() throws Exception {
        var session = user(owner.email).roles("OWNER");
        String sku = "SHOP-42";
        mvc.perform(
                        post("/products")
                                .with(session)
                                .with(csrf())
                                .param("sku", sku)
                                .param("barcode", "8901234567890")
                                .param("name", "Loose tea")
                                .param("categoryId", category.id.toString())
                                .param("unitType", "KG")
                                .param("unitLabel", "kg")
                                .param("sellingPrice", "300")
                                .param("gstRate", "5")
                                .param("avgDailyDemand", "2")
                                .param("safetyStock", "5")
                                .param("defaultLeadTimeDays", "2")
                                .param("orderingCost", "50")
                                .param("holdingCostPerUnit", "10")
                                .param("allowFractionalQty", "true")
                                .param("active", "true"))
                .andExpect(redirectedUrl("/products"));
        var lookup = products.lookup("(01)08901234567890(10)LOT-42(17)260520");
        mvc.perform(
                        post("/inventory/batches")
                                .with(session)
                                .with(csrf())
                                .param("productId", lookup.id().toString())
                                .param("number", "LOT-42")
                                .param("received", TODAY.toString())
                                .param("best", "")
                                .param("useBy", lookup.scan().useBy().toString())
                                .param("qty", "10")
                                .param("cost", "230"))
                .andExpect(redirectedUrl("/inventory/batches"));
        String body =
                """
                {"lines":[{"productId":"%d","qty":"0.500"}],"discount":"2.50","payment":"UPI"}
                """
                        .formatted(lookup.id());
        for (String path : List.of("/api/v1/preview", "/api/v1/checkout")) {
            mvc.perform(
                            post(path)
                                    .with(session)
                                    .with(csrf())
                                    .contentType("application/json")
                                    .content(body))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.total").value(155));
        }
        var batch = batches.findByProductId(lookup.id()).get(0);
        var invoice =
                jdbc.queryForObject(
                        "select reference_id from inventory_movements where"
                            + " movement_type='SALE_OUT' and batch_id=?",
                        Long.class,
                        batch.id);
        var bill = bills.findById(invoice).orElseThrow();
        mvc.perform(get("/sales/" + invoice + "/invoice").with(session))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("LOT-42")));
        mvc.perform(
                        post("/sales/" + invoice + "/return")
                                .with(session)
                                .with(csrf())
                                .param("allocation", allocation(bill).id.toString())
                                .param("qty", "0.500")
                                .param("restock", "true")
                                .param("reason", "Unopened"))
                .andExpect(redirectedUrl("/sales/" + invoice + "/invoice"));
        assertThat(balance(batch)).isEqualByComparingTo("10");
    }

    @Test
    void registration_ignoresElevatedRole_andRevokesAccess() throws Exception {
        String email = "newuser@example.org";
        mvc.perform(
                        post("/register")
                                .with(csrf())
                                .param("email", email)
                                .param("role", "OWNER")
                                .param("fullName", "New user")
                                .param("password", "ANewPassword123"))
                .andExpect(redirectedUrl("/login?registered"));
        var account = auth.current(email);
        assertThat(account.role).isEqualTo(Role.CASHIER);
        assertThat(account.passwordHash).startsWith("$2").doesNotContain("ANewPassword123");
        auth.change(account.id, Role.CASHIER, false, owner);
        mvc.perform(get("/pos").with(user(email).roles("CASHIER")))
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    void partialRefunds_prorateDiscountWithoutRoundingDrift() {
        var p = item();
        stock(p, "3", 3);
        var sale =
                sales.checkout(
                        new Checkout(
                                cart(p, "3").lines(),
                                n("10"),
                                PaymentMethod.CARD,
                                null,
                                null,
                                false),
                        owner);
        var a = allocation(sale);
        BigDecimal refunded = BigDecimal.ZERO;
        for (int i = 0; i < 3; i++)
            refunded =
                    refunded.add(
                            sales.returnGoods(sale.id, a.id, n("1"), true, "Resalable", owner)
                                    .refundAmount);
        assertThat(refunded).isEqualByComparingTo("305");
    }

    @Test
    void csv_reportsRowErrors_andNeutralizesFormulas() throws Exception {
        String header = csv.export("products").lines().findFirst().orElseThrow();
        String row = "NEW-1,,\"=SUM(1,2)\",,Staples,KG,kg,40,0,1,2,4,100,5,true,true";
        var results =
                csv.load(
                        (header + "\r\n" + row + "\r\n" + row).getBytes(StandardCharsets.UTF_8),
                        owner);
        assertThat(results.get(0)).contains("Added");
        assertThat(results.get(1)).contains("Duplicate");
        assertThat(csv.export("products")).contains("'=SUM(1,2)");
    }
}
