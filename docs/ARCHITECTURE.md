# How ShelfSense works

ShelfSense is a single-store Spring Boot application. One JVM serves MVC pages and a session-authenticated JSON API. The browser builds a cart, and the server owns stock eligibility, tax, discounts and prices.

## Request flow

1. Spring Security checks the session, role and CSRF token. A disabled account or stale role loses its session on the next protected request.
2. `controller.web` renders Thymeleaf views or accepts post/redirect/get forms. `controller.api` accepts validated checkout records and returns quotes, invoices, chart series and barcode matches.
3. `service` defines transaction boundaries. Repositories load JPA entities and acquire locks. References are scalar IDs backed by foreign keys. Open Session in View is disabled.
4. Flyway owns DDL. Hibernate validates the schema on startup. See [Database design](DATABASE_DESIGN.md).

## Selling stock

- The client requests a preview after each valid cart change. A quote is advisory and reserves nothing.
- Checkout consolidates duplicate lines and sorts by product ID. For each active product, it acquires a write lock on the product and then on its positive batches in ID order. This ordering prevents two tills from taking the same products in opposing orders.
- The allocator excludes passed Use By dates. A passed Best Before needs both permission in Settings and acknowledgement at checkout. A date equal to today remains eligible. The store clock uses Asia/Kolkata.
- Eligible batches sort by Use By if present, otherwise Best Before, undated last. Receipt date and batch ID break ties. A shortage reports sellable and blocked quantities.
- Checkout increments the business-day counter under a database lock, writes the bill, captures allocation costs and appends signed movements. All changes commit together. A failed transaction leaves no partial bill. The short counter lock is a throughput trade-off for a single store.

## Calculations

All stock and money arithmetic on the server uses BigDecimal. The browser increments quantities using integer thousandths. For each line the server rounds quantity × unit price to paise, then rounds the line GST half up. It subtracts the invoice discount after GST. The sample tax rates and receipt are for demonstrating store operations. Confirm the tax treatment and invoice requirements before real billing.

A return locks the original invoice and allocation's batch. The service checks cumulative quantity against the actual allocation. It calculates a proportionate share of the discounted bill, subtracts earlier refunds and settles any rounding difference on full return. Damaged goods create matching RETURN_IN and WASTE_OUT entries. The cashier must arrange the actual refund separately.

Daily net sales are billed amounts less refunds on their processing dates. Estimated gross profit excludes GST and uses allocation cost snapshots with a proportional tax adjustment on refunds. Waste cost is reported separately. The sales export shows original bill amounts. Top sellers use gross quantities sold, so cross-unit rankings should be interpreted with care.

## Replenishment

- Demand is total SALE_OUT quantity over today and the preceding 29 store dates divided by 30. Without sales, the product fallback applies.
- The reorder point is demand × delivery days + safety stock. Equal or lower sellable stock triggers an alert. EOQ uses the square root of 2 × 365 × daily demand × order cost divided by annual unit holding cost. It rounds up. Zero holding cost disables EOQ.
- The suggested amount is the larger of EOQ and the shortfall, rounded up to stock precision. Offers normalize grams to kg and ml to litres. A PACK is one sellable pack. Offer a box of 12 such packs as 12 PACK. The score is 70 × lowest price / price + 15 × (fastest days + 1) / (days + 1) + 3 × rating. A recommendation assumes prorated packs and uses unit costs rounded to paise.
- The Draft PO button recomputes the recommendation. Drafts can have multiple lines. Only an ordered PO can be received. Receipt locks the order, requires each lot number and posts all batches together.

## Operating boundaries

The application targets small data sets. Catalog views, report aggregation and table filtering use in-memory collections. Large stores should introduce paging and database aggregates. Browser alerts and POS availability refresh every 45 seconds while visible. Chart.js is loaded from a pinned CDN URL. Server-rendered figures remain available offline. There is no background scheduler, payment processing or external supplier submission.
