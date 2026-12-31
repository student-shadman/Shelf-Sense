# Database design

Use an empty database for this version. The Phase 1 UUID shop membership schema is a different design. Preserve its data separately. Never apply this initial migration over a populated Phase 1 schema or edit an applied Flyway migration in place.

| Profile | Storage | Flyway path |
| --- | --- | --- |
| dev (default) | H2 file under the process working directory, data/shelfsense.mv.db | db/migration/h2 |
| test | H2 in memory, shelfsense_test | db/migration/h2 |
| prod | PostgreSQL 16+, configured through environment variables | db/migration/postgresql |

H2 uses TIMESTAMP WITH TIME ZONE and PostgreSQL uses TIMESTAMPTZ. Business dates use DATE. Both vendors use generated identity keys and matching foreign keys, numeric checks and lookup indexes. SKU and barcode uniqueness supply their lookup indexes. Hibernate validates the selected schema. Add a matching versioned migration in each vendor directory for future changes.

## Relationships

```mermaid
erDiagram
  USERS ||--o{ SALES : bills
  USERS ||--o{ PURCHASE_ORDERS : creates
  USERS ||--o{ INVENTORY_MOVEMENTS : records
  USERS ||--o{ WASTE_RECORDS : records
  USERS ||--o{ SALES_RETURNS : processes
  CATEGORIES ||--o{ PRODUCTS : groups
  PRODUCTS ||--o{ SUPPLIER_PRODUCT_OFFERS : priced
  SUPPLIERS ||--o{ SUPPLIER_PRODUCT_OFFERS : offers
  SUPPLIERS ||--o{ PURCHASE_ORDERS : supplies
  SUPPLIERS o|--o{ STOCK_BATCHES : sources
  PURCHASE_ORDERS ||--|{ PURCHASE_ORDER_ITEMS : includes
  PRODUCTS ||--o{ PURCHASE_ORDER_ITEMS : requested
  PRODUCTS ||--o{ STOCK_BATCHES : holds
  SALES ||--|{ SALE_ITEMS : contains
  PRODUCTS ||--o{ SALE_ITEMS : sold
  SALE_ITEMS ||--|{ SALE_ITEM_BATCH_ALLOCATIONS : allocated
  STOCK_BATCHES ||--o{ SALE_ITEM_BATCH_ALLOCATIONS : fulfills
  SALES ||--o{ SALES_RETURNS : refunded
  SALES_RETURNS ||--|{ SALES_RETURN_ITEMS : contains
  SALE_ITEMS ||--o{ SALES_RETURN_ITEMS : reversed
  STOCK_BATCHES ||--o{ SALES_RETURN_ITEMS : traced
  STOCK_BATCHES ||--o{ INVENTORY_MOVEMENTS : changes
  STOCK_BATCHES ||--o{ WASTE_RECORDS : loses
```

| Tables | Responsibility |
| --- | --- |
| users, audit_logs | Credentials and access state. Audit records snapshot the acting email. |
| categories, products | Catalog, pricing and replenishment policy. Products never store balances. |
| suppliers, supplier_product_offers | Contact details, pack terms and normalized costs. |
| purchase_orders, purchase_order_items | Status, cost and lot details at receipt. |
| stock_batches | Unique product and lot pair, expiry dates, original and remaining quantity, unit cost and version. |
| sales, sale_items, sale_item_batch_allocations | Invoice header, line price and exact batch splits including returned quantities and historical costs. |
| sales_returns, sales_return_items | Refund, original line, batch and disposition. |
| inventory_movements, waste_records | Signed batch ledger and cost attributed to losses. References use document type and ID. |
| alert_threshold_config, invoice_counters | Store policy and per-date transactional numbering. |

## Reconciliation

The following query should return no rows.

```sql
SELECT b.id, b.available_quantity, COALESCE(SUM(m.quantity_change),0) AS ledger
FROM stock_batches b
LEFT JOIN inventory_movements m ON m.batch_id=b.id
GROUP BY b.id,b.available_quantity
HAVING b.available_quantity <> COALESCE(SUM(m.quantity_change),0);
```

For a local file backup, stop ShelfSense and copy the entire data directory. Use PostgreSQL backup tools and rehearse a restore before relying on production data.
