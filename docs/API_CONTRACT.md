# ShelfSense API v1

Sign in at [the local login page](http://localhost:8080/login). The API uses the same session. Owners can open [Swagger UI](http://localhost:8080/swagger-ui.html) and [OpenAPI JSON](http://localhost:8080/v3/api-docs). In Swagger, execute the CSRF request and paste the returned token into Authorize for the current login.

| Method and path | Access | Result |
| --- | --- | --- |
| GET /api/v1/csrf | Any user | Current header name and CSRF token |
| GET /api/v1/barcode?code=... | Any user | Active product ID, name, GTIN and any parsed lot and dates |
| GET /api/v1/availability | Any user | Active product prices, available quantities as decimal strings, next dates and role-filtered alert counts |
| GET /api/v1/charts | Owner, manager | Seven daily totals, expiry counts and loss by reason |
| POST /api/v1/preview | Owner, manager, cashier | Price, GST, totals and proposed allocations without a stock change |
| POST /api/v1/checkout | Owner, manager, cashier | Committed sale ID, invoice number and total |
| GET /actuator/health | Public | Minimal health status |

Send JSON with Content-Type application/json and the X-CSRF-TOKEN header. Obtain a fresh token after authentication. Use a product ID from the current store. This example uses the first product in a new development database.

```json
{
  "lines": [{"productId": 1, "qty": "12.000"}],
  "discount": "0.00",
  "payment": "UPI",
  "customer": null,
  "phone": null,
  "acceptBestBefore": false
}
```

Payment options are CASH, UPI and CARD. Quantity has at most three decimal places. Products configured for whole units reject fractions. A cart accepts 1–100 lines. The server merges repeated products, reads current prices, and checks expiry again under lock. Use the returned invoice ID with /sales/{id}/invoice. After a timeout check Sales history before resubmitting. Checkout creates a new bill on each successful call.

The scanner supports 8-, 12-, 13- and 14-digit codes and parenthesized GS1 identifiers, for example `(01)08901234567890(10)LOT-42(15)270501(17)270510`. Dates use YYMMDD in the 2000s. Day 00 indicates month end. The parser extracts identifiers and does not validate check digits. POS uses the product identifier and applies FEFO. Opening stock also reads the scanned batch and dates.

Validation, unavailable stock and business-rule failures return HTTP 400 with a detail message. Missing records return 404. An unauthenticated API read returns 401. Role and CSRF denials return 403. No write is performed by GET endpoints.

## CSV

Owners and managers can download /reports/products.csv, /reports/batches.csv, /reports/sales.csv, /reports/movements.csv and /reports/waste.csv. The products export is the import template. Keep the exact header, use UTF-8, and send a multipart file field named `file` to /products/import. Use existing category names and new SKUs. Accepted rows commit individually and each row receives a result. The file limit is 1 MB and the row limit is 1,000. Spreadsheet-sensitive text gets a leading apostrophe on export. Preserve barcode columns as text when editing.
