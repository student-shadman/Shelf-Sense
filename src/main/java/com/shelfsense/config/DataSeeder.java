package com.shelfsense.config;

import static com.shelfsense.util.Rules.*;

import com.shelfsense.dto.Checkout;
import com.shelfsense.dto.ProductForm;
import com.shelfsense.entity.Category;
import com.shelfsense.entity.Product;
import com.shelfsense.entity.PurchaseOrder;
import com.shelfsense.entity.PurchaseOrderItem;
import com.shelfsense.entity.User;
import com.shelfsense.enums.PaymentMethod;
import com.shelfsense.enums.PurchaseOrderStatus;
import com.shelfsense.enums.Role;
import com.shelfsense.enums.UnitType;
import com.shelfsense.enums.WasteReason;
import com.shelfsense.repository.PurchaseOrderItemRepository;
import com.shelfsense.repository.PurchaseOrderRepository;
import com.shelfsense.repository.UserRepository;
import com.shelfsense.service.AuthService;
import com.shelfsense.service.CategoryService;
import com.shelfsense.service.ExpiryAndWasteService;
import com.shelfsense.service.InventoryService;
import com.shelfsense.service.ProductService;
import com.shelfsense.service.SaleService;
import com.shelfsense.service.SupplierService;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
@Profile("dev & !prod")
public class DataSeeder implements CommandLineRunner {
    private final UserRepository user;
    private final AuthService auth;
    private final CategoryService category;
    private final ProductService products;
    private final SupplierService vendors;
    private final InventoryService inventory;
    private final ExpiryAndWasteService expiry;
    private final SaleService sales;
    private final PurchaseOrderRepository purchaseOrder;
    private final PurchaseOrderItemRepository purchaseOrderItem;
    private final Clock clock;

    public DataSeeder(
            UserRepository user,
            AuthService auth,
            CategoryService category,
            ProductService products,
            SupplierService vendors,
            InventoryService inventory,
            ExpiryAndWasteService expiry,
            SaleService sales,
            PurchaseOrderRepository purchaseOrder,
            PurchaseOrderItemRepository purchaseOrderItem,
            Clock clock) {
        this.user = user;
        this.auth = auth;
        this.category = category;
        this.products = products;
        this.vendors = vendors;
        this.inventory = inventory;
        this.expiry = expiry;
        this.sales = sales;
        this.purchaseOrder = purchaseOrder;
        this.purchaseOrderItem = purchaseOrderItem;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (user.count() != 0) return;
        User owner = auth.create("Aarav Mehta", "owner@shelfsense.local", "Owner@123", Role.OWNER);
        auth.create("Mira Shah", "manager@shelfsense.local", "Manager@123", Role.MANAGER);
        User cashier =
                auth.create("Neha Rao", "cashier@shelfsense.local", "Cashier@123", Role.CASHIER);
        User staff =
                auth.create(
                        "Arjun Das", "staff@shelfsense.local", "Staff@123", Role.INVENTORY_STAFF);
        var today = LocalDate.now(clock);
        var opening = today.minusDays(8);
        var start = opening.atTime(8, 0).atZone(clock.getZone()).toInstant();
        List<Category> categories = new ArrayList<>();
        for (String name :
                List.of(
                        "Dairy & Eggs",
                        "Bakery",
                        "Staples & Grains",
                        "Cooking Oils",
                        "Snacks & Biscuits",
                        "Beverages")) categories.add(category.save(null, name, null));
        var suppliers =
                List.of(
                        vendors.save(
                                null,
                                "Sahyadri Foods",
                                "Anita",
                                null,
                                null,
                                "Pune",
                                1,
                                bd("4.9"),
                                true),
                        vendors.save(
                                null,
                                "Deccan Wholesale",
                                "Rohan",
                                null,
                                null,
                                "Nashik",
                                5,
                                bd("3.8"),
                                true),
                        vendors.save(
                                null,
                                "Green Basket Co.",
                                "Jaya",
                                null,
                                null,
                                "Mumbai",
                                2,
                                bd("4.8"),
                                true));
        List<PurchaseOrder> orders = new ArrayList<>();
        for (var s : suppliers) {
            orders.add(
                    purchaseOrder.save(
                            new PurchaseOrder(
                                    "PO-100" + s.id,
                                    s.id,
                                    opening.minusDays(s.leadTimeDays),
                                    opening,
                                    opening,
                                    PurchaseOrderStatus.RECEIVED,
                                    ZERO,
                                    "Opening delivery",
                                    owner.id,
                                    start)));
        }
        // Name | category | unit | selling price | GST | cost | opening balance | expiry | safety
        // stock
        String[] items = {
            "Full Cream Milk 1L|0|PCS|68|0|54|10|1|12", "Paneer 200g|0|PACK|95|5|74|4|2|8",
            "Whole Wheat Bread|1|PACK|45|0|32|12|6|6", "Basmati Rice|2|KG|135|5|95|7|180|10",
            "Chakki Atta|2|KG|48|5|37|85|65|12", "Toor Dal|2|KG|162|5|127|32|130|6",
            "Mustard Oil 1L|3|PCS|169|5|141|18|150|6", "Marie Biscuits|4|PACK|30|18|23|20|10|6",
            "Masala Tea 250g|5|PACK|145|5|109|23|160|5", "Sugar|2|KG|46|5|39|40|240|8",
            "Orange Soda 750ml|5|PCS|45|28|31|32|85|6", "Curd 400g|0|PCS|42|0|33|15|7|5",
            "Sunflower Oil|3|LITRE|155|5|129|25|125|5", "Butter Cookies|4|PACK|65|18|48|8|14|3",
            "Multigrain Buns|1|PACK|54|0|38|6|-1|4", "Basmati Rice 5kg|2|PACK|620|5|480|8|200|3"
        };
        List<Product> list = new ArrayList<>();
        for (int i = 0; i < items.length; i++) {
            String[] v = items[i].split("[|]");
            var unit = UnitType.valueOf(v[2]);
            boolean fractional = unit == UnitType.KG || unit == UnitType.LITRE;
            var p =
                    products.save(
                            new ProductForm(
                                    null,
                                    "SS-" + (1001 + i),
                                    ean(i),
                                    v[0],
                                    null,
                                    categories.get(Integer.parseInt(v[1])).id,
                                    unit,
                                    unit.name().toLowerCase(Locale.ROOT),
                                    bd(v[3]),
                                    bd(v[4]),
                                    bd("2"),
                                    bd(v[8]),
                                    3,
                                    bd("100"),
                                    bd("5"),
                                    fractional,
                                    true),
                            owner);
            list.add(p);
            var po = orders.get(i % 3);
            var cost = bd(v[5]);
            var qty = bd(v[6]);
            boolean hard = i == 0 || i == 1 || i == 2 || i == 11 || i == 14;
            var date = today.plusDays(Integer.parseInt(v[7]));
            String number = i == 0 ? "MILK-A" : "LOT-" + (101 + i);
            var batch =
                    inventory.receive(
                            p.id,
                            po.supplierId,
                            number,
                            opening,
                            hard ? date : null,
                            hard ? null : date,
                            qty,
                            cost,
                            po.id,
                            staff);
            po.totalAmount = po.totalAmount.add(qty.multiply(cost));
            purchaseOrderItem.save(
                    new PurchaseOrderItem(
                            po.id,
                            p.id,
                            qty,
                            cost,
                            number,
                            batch.useByDate,
                            batch.bestBeforeDate,
                            qty.multiply(cost)));
            if (i != 3)
                vendors.offer(
                        po.supplierId,
                        p.id,
                        bd("1"),
                        unit,
                        cost,
                        suppliers.get(i % 3).leadTimeDays,
                        null);
            if (i == 0) {
                inventory.receive(
                        p.id,
                        po.supplierId,
                        "MILK-B",
                        opening,
                        today.plusDays(5),
                        null,
                        bd("20"),
                        cost,
                        null,
                        staff);
                inventory.receive(
                        p.id,
                        po.supplierId,
                        "MILK-C",
                        opening,
                        today.plusDays(12),
                        null,
                        bd("15"),
                        cost,
                        null,
                        staff);
            }
            if (i == 1)
                inventory.receive(
                        p.id,
                        null,
                        "PN-OLD",
                        opening,
                        today.minusDays(2),
                        null,
                        bd("3"),
                        cost,
                        null,
                        staff);
            if (i == 13)
                inventory.receive(
                        p.id,
                        null,
                        "BC-OLD",
                        opening,
                        null,
                        today.minusDays(1),
                        bd("2"),
                        cost,
                        null,
                        staff);
            if (i == 4 || i == 6 || i == 10)
                inventory.receive(
                        p.id,
                        po.supplierId,
                        "LOT-" + (301 + i),
                        opening,
                        null,
                        today.plusDays(250),
                        bd("12"),
                        cost,
                        null,
                        staff);
            if (i == 7)
                expiry.writeOff(batch.id, bd("1"), WasteReason.DAMAGED, "Torn packaging", staff);
        }
        Long rice = list.get(3).id;
        vendors.offer(suppliers.get(0).id, rice, bd("5"), UnitType.KG, bd("500"), 1, null);
        vendors.offer(suppliers.get(1).id, rice, bd("10"), UnitType.KG, bd("900"), 5, null);
        vendors.offer(suppliers.get(2).id, rice, bd("5"), UnitType.KG, bd("475"), 2, null);
        int[] quantities = {2, 4, 3, 6, 4, 7, 8};
        for (int d = 0; d < 7; d++) {
            var day = today.minusDays(6 - d);
            for (int k = 0; k < 2; k++) {
                var lines =
                        List.of(
                                new Checkout.Line(
                                        list.get(k == 0 ? 4 : 9).id,
                                        BigDecimal.valueOf(quantities[d])),
                                new Checkout.Line(
                                        list.get(k == 0 ? 6 : 10).id,
                                        BigDecimal.valueOf(1 + d % 3)));
                Instant when = day.atTime(10 + k * 5, 15).atZone(clock.getZone()).toInstant();
                if (when.isAfter(clock.instant())) when = clock.instant();
                sales.checkoutAt(
                        new Checkout(
                                lines,
                                ZERO,
                                PaymentMethod.values()[(d + k) % 3],
                                null,
                                null,
                                false),
                        cashier,
                        when);
            }
        }
    }

    private static BigDecimal bd(String value) {
        return new BigDecimal(value);
    }

    private static String ean(int i) {
        String prefix = Long.toString(890123456100L + i);
        int sum = 0;
        for (int j = 0; j < 12; j++) sum += (prefix.charAt(j) - '0') * (j % 2 == 0 ? 1 : 3);
        return prefix + (10 - sum % 10) % 10;
    }
}
