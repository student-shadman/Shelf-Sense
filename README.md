# ShelfSense

Live URL is ready :
https://shelf-sense-nx41.onrender.com

**Every batch. Every sale. In sight.**

ShelfSense is a single-store grocery inventory and billing system. It helps a shop decide what it can sell today, which batch to use first, what was lost to waste and when to reorder. Quantities live on batches, so each sale and return can be traced to the goods involved.

## Quick start on Windows

Install a Java 17 JDK. Use the included Maven wrapper. The first Maven run needs an internet connection for dependencies. The default development profile binds to the loopback interface and needs no external database.

```powershell
git clone https://github.com/student-shadman/ShelfSense.git
Set-Location ShelfSense
java -version
.\mvnw.cmd spring-boot:run
```

Open [ShelfSense on localhost](http://localhost:8080/login). Expand **Demo accounts**, pick a role and sign in. Check [application health](http://localhost:8080/actuator/health) for UP. Stop a foreground process with Ctrl+C. Run a single instance on port 8080 at a time.

| Role | Email | Development password |
| --- | --- | --- |
| Owner | owner@shelfsense.local | Owner@123 |
| Manager | manager@shelfsense.local | Manager@123 |
| Cashier | cashier@shelfsense.local | Cashier@123 |
| Inventory staff | staff@shelfsense.local | Staff@123 |

On the first development launch, the seeder creates 16 products, 6 categories, 3 suppliers, 3 received orders, 14 sales across a week and a recorded write-off. Data lives in `./data/shelfsense.mv.db`. Reuse the same working directory across launches. The demo dates age with the actual calendar. A restart preserves transactions and does not refresh expiry dates or duplicate the seed.

**Try the register.** Choose Full Cream Milk 1L and change the quantity to 12. A fresh database previews 10 from MILK-A and 2 from MILK-B. The total is ₹816. See the [three-minute walkthrough](docs/DEMO_GUIDE.md) for returns, supplier comparison and restocking.

## Build and test

```powershell
.\mvnw.cmd test
.\mvnw.cmd clean package
java -jar .\target\shelfsense-0.1.0.jar
```

On macOS or Linux use `sh mvnw test` and `sh mvnw spring-boot:run`. The tests use a fixed clock and a separate in-memory H2 database. They cover real transactions, competing checkouts, FEFO, expiry gates, returns, purchasing, pricing, CSV handling, role enforcement and a web checkout round trip. Reports are under `target/surefire-reports`.

## What the system does

| Area | Workflow |
| --- | --- |
| Store overview | Five KPI cards, seven-day sales and estimated profit, expiry distribution and recent activity |
| Catalog | Categories, product pricing and GST, CSV export and row-validated bulk creation |
| Inventory | Opening batches, scanned lot dates, physical counts, expiry windows, loss write-offs and a signed ledger |
| Billing | Keyboard-wedge lookup, category filters, exact server quotes, printable invoices and partial returns |
| Purchasing | Compare cost per kg, litre or piece, rank offers, create multi-line orders and receive batches |
| Replenishment | Demand from 30 days of sales or product defaults, reorder points, EOQ and draft orders |
| Administration | Role assignment, account status, expiry policy, audit history and API explorer |

Use **F2** or **/** to focus product search and **F9** to complete a valid sale. Chart.js comes from a CDN with a table fallback. The application records payment methods and refunds locally. It never charges a card or sends a purchase order.

## Design

Java 17 and Spring Boot 3.5.7 power a modular monolith. Spring MVC and Thymeleaf serve the UI. Spring Security handles login and permissions. Spring Data JPA persists entities. Flyway manages per-vendor migrations and Hibernate validates them. The browser uses CSS, vanilla JavaScript and Chart.js. Apache Commons CSV handles import and export. Springdoc exposes [Swagger UI](http://localhost:8080/swagger-ui.html) to owners.

- [Architecture and formulas](docs/ARCHITECTURE.md)
- [Database design and ER diagram](docs/DATABASE_DESIGN.md)
- [API contract](docs/API_CONTRACT.md)
- [Security and access matrix](docs/SECURITY_CHECKLIST.md)

## PostgreSQL profile

The blank `.env.example` lists the required connection and first-run owner variables. Set them in the process environment as shown below. Spring Boot does not automatically load a local `.env` file. Keep populated files and database credentials out of Git.

Use PostgreSQL 16 or later with a new, empty database and a dedicated database account with migration permissions. The production profile does not seed demo data. An empty store requires initial owner credentials. Use HTTPS for production access because the session cookie is Secure. Replace the sample connection details. Run these commands in a separate PowerShell window.

```powershell
$env:SPRING_PROFILES_ACTIVE = "prod"
$env:DB_URL = "jdbc:postgresql://localhost:5432/shelfsense"
$env:DB_USERNAME = "postgres"
$env:DB_PASSWORD = Read-Host "PostgreSQL password" -MaskInput
$env:STORE_OWNER_EMAIL = Read-Host "Initial owner email"
$env:STORE_OWNER_PASSWORD = Read-Host "Initial owner password" -MaskInput
.\mvnw.cmd spring-boot:run
```

The masked prompts require PowerShell 7. Remove the two owner variables after initialization. Public registration defaults to off in production. For controlled staff enrollment, enable `STORE_REGISTRATION=true` only on an access-restricted deployment. Registration creates cashiers. Owners adjust roles in Settings. Close the production shell to discard the temporary environment variables. Read the deployment checklist before using real store records.

This version uses a new schema. It does not upgrade an existing Phase 1 shop-membership database. Keep that database separate.

## Screenshots to capture

Capture the dashboard, a two-batch milk preview and the supplier comparison after starting a fresh demo store. Use sample data for portfolio screenshots.

## Interview talking points

- Why separate Use By and Best Before? Demonstrate the blocked buns and the acknowledgement for cookies.
- Why lock stock if the register already shows availability? Show how two tills can preview the same balance and why checkout must recheck it.
- Why save batch costs on the allocation? Trace a sale, a partial return and the effect of a damaged item on the waste ledger.
- Why can the lowest price lose the recommendation? Walk through normalized prices, delivery days, reliability and the weighted score.
