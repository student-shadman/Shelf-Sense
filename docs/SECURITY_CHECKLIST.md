# Access and deployment checklist

| Capability | Owner | Manager | Cashier | Inventory staff |
| --- | :---: | :---: | :---: | :---: |
| Dashboard, reports, CSV, restocking | Yes | Yes | — | — |
| Product list and details | Yes | Yes | — | Yes |
| Change catalog and categories | Yes | Yes | — | — |
| Stock receipt, counts, waste, ledger | Yes | Yes | — | Yes |
| POS, invoice history and returns | Yes | Yes | Yes | — |
| Suppliers, offers and purchase orders | Yes | Yes | — | — |
| Settings, user administration, audit and Swagger UI | Yes | — | — | — |
| Barcode lookup and register availability | Yes | Yes | Yes | Yes |

## Implemented controls

- Spring Security enforces server-side URL authorization, form login and POST logout. Cashiers open directly at the register. Inventory staff open at Stock batches.
- BCrypt strength 10 stores password hashes. The registration request never accepts a role. New self-registrations receive CASHIER. Registration defaults to disabled in production.
- Production requires an initial owner supplied through environment variables for an empty store. No sample products or demo accounts are created there.
- CSRF stays enabled on form and API writes. Sessions expire after 30 minutes. Cookies use HttpOnly and SameSite Lax. Production also sets Secure.
- The owner cannot remove their own access. Account status and role are checked on subsequent requests. Successful logins, registrations, price changes, physical counts, policy changes and access changes are audited.
- Typed input validation, escaped Thymeleaf output, client text nodes, parameterized database requests, numeric constraints and spreadsheet formula escaping protect input and output boundaries.
- Only minimal actuator health is public. The application exposes no ledger update or deletion operation. Hibernate treats ledger and audit entities as immutable. A privileged database administrator can still alter database contents.

## Before handling real customer records

- Run the production profile behind HTTPS. Restrict database access and keep credentials outside source control. Remove first-run owner credentials from the environment after initialization.
- Use an access-controlled registration process. With public registration enabled, any registrant can immediately operate a till. Existing sessions should be reviewed after role changes.
- Limit log access, define retention for optional customer details, and protect downloaded CSV files and backups. Establish recovery procedures for owner access and restore tests.
- Review dependency patches, login rate limiting, monitoring, payment procedures and local invoice requirements. The example store has no payment gateway, automated tax filing, MFA, account recovery flow or externally tamper-proof audit archive.
