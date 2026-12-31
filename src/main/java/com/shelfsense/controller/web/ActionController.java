package com.shelfsense.controller.web;

import static com.shelfsense.util.Rules.*;

import com.shelfsense.dto.ProductForm;
import com.shelfsense.entity.User;
import com.shelfsense.enums.Role;
import com.shelfsense.enums.UnitType;
import com.shelfsense.enums.WasteReason;
import com.shelfsense.service.AuthService;
import com.shelfsense.service.CategoryService;
import com.shelfsense.service.CsvService;
import com.shelfsense.service.ExpiryAndWasteService;
import com.shelfsense.service.InventoryService;
import com.shelfsense.service.ProductService;
import com.shelfsense.service.PurchaseService;
import com.shelfsense.service.RestockingService;
import com.shelfsense.service.SaleService;
import com.shelfsense.service.SupplierService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.validation.BindingResult;
import com.shelfsense.exception.BusinessRuleException;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.security.Principal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

@Controller
public class ActionController {
    private final AuthService auth;
    private final ProductService products;
    private final CategoryService categories;
    private final InventoryService inventory;
    private final ExpiryAndWasteService expiry;
    private final SupplierService vendors;
    private final PurchaseService orders;
    private final RestockingService restock;
    private final SaleService sales;
    private final CsvService csv;

    public ActionController(
            AuthService auth,
            ProductService products,
            CategoryService categories,
            InventoryService inventory,
            ExpiryAndWasteService expiry,
            SupplierService vendors,
            PurchaseService orders,
            RestockingService restock,
            SaleService sales,
            CsvService csv) {
        this.auth = auth;
        this.products = products;
        this.categories = categories;
        this.inventory = inventory;
        this.expiry = expiry;
        this.vendors = vendors;
        this.orders = orders;
        this.restock = restock;
        this.sales = sales;
        this.csv = csv;
    }

    private String done(RedirectAttributes flash, String url, String message) {
        flash.addFlashAttribute("success", message);
        return "redirect:/" + url;
    }

    private User actor(Principal principal) {
        return auth.current(principal.getName());
    }

    public record TeamMember(
            @NotBlank @Size(max = 100) String fullName,
            @NotBlank @Email @Size(max = 254) String email,
            @NotBlank @Size(min = 8, max = 72) String password,
            @NotNull Role role) {
        @Override
        public String toString() {
            return "TeamMember[redacted]";
        }
    }

    @PostMapping("/settings/members")
    public String addMember(@Valid @ModelAttribute TeamMember member, BindingResult validation,
                            Principal principal, RedirectAttributes flash) {
        try {
            require(!validation.hasErrors(),
                    "Enter a name, valid email, role and password of 8–72 characters.");
            auth.addMember(member.fullName(), member.email(), member.password(), member.role(),
                    actor(principal));
            return done(flash, "settings", "Team member added. They can now sign in.");
        } catch (BusinessRuleException ex) {
            flash.addFlashAttribute("memberError", ex.getMessage());
        } catch (org.springframework.dao.DataIntegrityViolationException ex) {
            flash.addFlashAttribute("memberError", "This email is already registered.");
        }
        return "redirect:/settings#team";
    }

    @PostMapping("/products")
    public String save(@Valid @ModelAttribute ProductForm form, Principal p, RedirectAttributes f) {
        products.save(form, actor(p));
        return done(f, "products", "Product saved");
    }

    @PostMapping("/categories")
    public String category(
            @RequestParam(required = false) Long id,
            @RequestParam String name,
            @RequestParam String description,
            RedirectAttributes f) {
        categories.save(id, name, description);
        return done(f, "categories", "Category saved");
    }

    @PostMapping("/inventory/batches")
    public String batch(
            @RequestParam Long productId,
            @RequestParam(required = false) Long supplierId,
            @RequestParam String number,
            @RequestParam LocalDate received,
            @RequestParam(required = false) LocalDate useBy,
            @RequestParam(required = false) LocalDate best,
            @RequestParam BigDecimal qty,
            @RequestParam BigDecimal cost,
            Principal p,
            RedirectAttributes f) {
        inventory.receive(
                productId, supplierId, number, received, useBy, best, qty, cost, null, actor(p));
        return done(f, "inventory/batches", "Batch received");
    }

    @PostMapping("/inventory/adjust")
    public String adjust(
            @RequestParam Long id,
            @RequestParam BigDecimal counted,
            @RequestParam String reason,
            Principal p,
            RedirectAttributes f) {
        inventory.adjust(id, counted, reason, actor(p));
        return done(f, "inventory/batches", "Count reconciled");
    }

    @PostMapping("/expiry/waste")
    public String waste(
            @RequestParam Long id,
            @RequestParam BigDecimal qty,
            @RequestParam WasteReason reason,
            @RequestParam String notes,
            Principal p,
            RedirectAttributes f) {
        expiry.writeOff(id, qty, reason, notes, actor(p));
        return done(f, "expiry", "Waste recorded and stock updated");
    }

    @PostMapping("/sales/{id}/return")
    public String refund(
            @PathVariable Long id,
            @RequestParam Long allocation,
            @RequestParam BigDecimal qty,
            @RequestParam boolean restock,
            @RequestParam String reason,
            Principal p,
            RedirectAttributes f) {
        var refund = sales.returnGoods(id, allocation, qty, restock, reason, actor(p));
        return done(
                f, "sales/" + id + "/invoice", "Return recorded • Refund ₹" + refund.refundAmount);
    }

    @PostMapping("/suppliers")
    public String supplier(
            @RequestParam(required = false) Long id,
            @RequestParam String name,
            @RequestParam String contact,
            @RequestParam String phone,
            @RequestParam String email,
            @RequestParam String address,
            @RequestParam int lead,
            @RequestParam BigDecimal rating,
            @RequestParam(defaultValue = "false") boolean active,
            RedirectAttributes f) {
        vendors.save(id, name, contact, phone, email, address, lead, rating, active);
        return done(f, "suppliers", "Supplier saved");
    }

    @PostMapping("/suppliers/offer")
    public String offer(
            @RequestParam Long supplierId,
            @RequestParam Long productId,
            @RequestParam BigDecimal size,
            @RequestParam UnitType unit,
            @RequestParam BigDecimal price,
            @RequestParam int lead,
            @RequestParam String notes,
            RedirectAttributes f) {
        vendors.offer(supplierId, productId, size, unit, price, lead, notes);
        return done(f, "suppliers/compare", "Offer added");
    }

    @PostMapping("/restocking/draft")
    public String restock(@RequestParam Long id, Principal p, RedirectAttributes f) {
        var po = restock.draft(id, actor(p));
        return done(f, "purchases", po.poNumber + " drafted");
    }

    @PostMapping("/purchases")
    public String purchase(
            @RequestParam Long supplierId,
            @RequestParam Long productId,
            @RequestParam BigDecimal qty,
            @RequestParam BigDecimal cost,
            @RequestParam(required = false) LocalDate expected,
            @RequestParam String notes,
            Principal p,
            RedirectAttributes f) {
        orders.draft(supplierId, productId, qty, cost, expected, notes, actor(p));
        return done(f, "purchases", "Draft created");
    }

    @PostMapping("/purchases/line")
    public String add(
            @RequestParam Long id,
            @RequestParam Long productId,
            @RequestParam BigDecimal qty,
            @RequestParam BigDecimal cost,
            RedirectAttributes f) {
        orders.addLine(id, productId, qty, cost);
        return done(f, "purchases", "Order line added");
    }

    @PostMapping("/purchases/status")
    public String status(
            @RequestParam Long id, @RequestParam boolean cancel, RedirectAttributes f) {
        orders.change(id, cancel);
        return done(f, "purchases", "Order updated");
    }

    private LocalDate date(String text) {
        return clean(text) == null ? null : LocalDate.parse(text);
    }

    @PostMapping("/purchases/receive")
    public String receive(
            @RequestParam Long id,
            @RequestParam Map<String, String> data,
            Principal p,
            RedirectAttributes f) {
        Map<Long, PurchaseService.Receipt> receipts = new HashMap<>();
        data.forEach(
                (k, v) -> {
                    if (k.matches("lot[0-9]{1,18}")) {
                        var line = Long.valueOf(k.substring(3));
                        receipts.put(
                                line,
                                new PurchaseService.Receipt(
                                        v,
                                        date(data.get("use" + line)),
                                        date(data.get("best" + line))));
                    }
                });
        orders.receive(id, receipts, actor(p));
        return done(f, "purchases", "Stock received");
    }

    @PostMapping("/settings/policy")
    public String policy(
            @RequestParam int critical,
            @RequestParam int warning,
            @RequestParam int upcoming,
            @RequestParam(defaultValue = "false") boolean allow,
            Principal p,
            RedirectAttributes f) {
        expiry.configure(critical, warning, upcoming, allow, actor(p));
        return done(f, "settings", "Expiry policy updated");
    }

    @PostMapping("/settings/access")
    public String access(
            @RequestParam Long id,
            @RequestParam Role role,
            @RequestParam(defaultValue = "false") boolean active,
            Principal p,
            RedirectAttributes f) {
        auth.change(id, role, active, actor(p));
        return done(f, "settings", "Access updated");
    }

    @GetMapping("/reports/{type}.csv")
    @ResponseBody
    public org.springframework.http.ResponseEntity<String> download(@PathVariable String type)
            throws java.io.IOException {
        String data = csv.export(type);
        return org.springframework.http.ResponseEntity.ok()
                .header("Content-Disposition", "attachment; filename=" + type + ".csv")
                .header("Content-Type", "text/csv; charset=UTF-8")
                .body(data);
    }

    @PostMapping("/products/import")
    public String upload(
            @RequestParam org.springframework.web.multipart.MultipartFile file,
            Principal p,
            RedirectAttributes f)
            throws java.io.IOException {
        f.addFlashAttribute("results", csv.load(file.getBytes(), actor(p)));
        return "redirect:/products";
    }
}
