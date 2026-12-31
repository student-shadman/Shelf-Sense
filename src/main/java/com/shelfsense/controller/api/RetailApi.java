package com.shelfsense.controller.api;

import static com.shelfsense.util.Rules.*;

import com.shelfsense.dto.Checkout;
import com.shelfsense.enums.Role;
import com.shelfsense.service.AuthService;
import com.shelfsense.service.ProductService;
import com.shelfsense.service.ReportService;
import com.shelfsense.service.RestockingService;
import com.shelfsense.service.SaleService;

import jakarta.validation.Valid;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.security.Principal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1")
public class RetailApi {
    private final AuthService auth;
    private final ProductService products;
    private final SaleService sales;
    private final RestockingService restock;
    private final ReportService reports;

    public RetailApi(
            AuthService auth,
            ProductService products,
            SaleService sales,
            RestockingService restock,
            ReportService reports) {
        this.auth = auth;
        this.products = products;
        this.sales = sales;
        this.restock = restock;
        this.reports = reports;
    }

    @GetMapping("/barcode")
    public ProductService.Lookup lookup(@RequestParam String code) {
        return products.lookup(code);
    }

    @GetMapping("/csrf")
    public Map<String, String> csrf(org.springframework.security.web.csrf.CsrfToken token) {
        return Map.of("header", token.getHeaderName(), "token", token.getToken());
    }

    public record Availability(
            Long id, String qty, String price, LocalDate next, boolean pastBest) {}

    public record Snapshot(long urgent, long reorders, List<Availability> products) {}

    @GetMapping("/availability")
    public Snapshot availability(Principal principal) {
        var data = restock.catalog();
        var role = auth.current(principal.getName()).role;
        List<Availability> rows =
                data.rows().stream()
                        .filter(r -> r.product().active)
                        .map(
                                r ->
                                        new Availability(
                                                r.product().id,
                                                r.sellable().stripTrailingZeros().toPlainString(),
                                                r.product().sellingPrice.toPlainString(),
                                                r.next(),
                                                r.pastBest()))
                        .toList();
        return new Snapshot(
                role == Role.CASHIER ? 0 : data.urgent(),
                role == Role.OWNER || role == Role.MANAGER ? data.reorders() : 0,
                rows);
    }

    @io.swagger.v3.oas.annotations.security.SecurityRequirement(name = "csrf")
    @PostMapping("/preview")
    public SaleService.Quote preview(@Valid @RequestBody Checkout cart) {
        return sales.preview(cart);
    }

    public record Receipt(Long id, String invoice, BigDecimal total) {}

    @io.swagger.v3.oas.annotations.security.SecurityRequirement(name = "csrf")
    @PostMapping("/checkout")
    public Receipt checkout(@Valid @RequestBody Checkout cart, Principal principal) {
        var sale = sales.checkout(cart, auth.current(principal.getName()));
        return new Receipt(sale.id, sale.invoiceNumber, sale.totalAmount);
    }

    @GetMapping("/charts")
    public Map<String, Object> charts() {
        var report = reports.build(restock.catalog());
        return Map.of(
                "trend",
                report.trend(),
                "distribution",
                report.distribution(),
                "losses",
                report.losses());
    }
}
