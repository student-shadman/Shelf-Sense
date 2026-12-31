# Three-minute walkthrough

Use a newly seeded development database for these quantities. Dates are set on the first launch and continue aging. Start a separate working directory with the packaged JAR for a fresh demonstration without disturbing an existing store.

1. **0:00–0:25** Open [ShelfSense](http://localhost:8080/login), expand Demo accounts and choose the owner. Point out today's sales, the seven-day bars and the expiry distribution.
2. **0:25–0:55** Open Expiry & waste and filter to EXPIRED. Compare the blocked Multigrain Buns with Butter Cookies past Best Before. Show the disabled buns card in Point of sale.
3. **0:55–1:30** Click Full Cream Milk 1L. Enter 12. The preview takes 10 from MILK-A and 2 from MILK-B, totaling ₹816. Select UPI and complete the example sale. Inspect the printed batch splits. Return one unopened unit to MILK-B and check the movement ledger.
4. **1:30–2:00** Open Suppliers → Compare prices. Search Basmati Rice. Compare ₹500/5 kg, ₹900/10 kg and ₹475/5 kg. Explain why the fastest reliable supplier can beat the lowest price on the weighted score.
5. **2:00–2:35** In Restocking, search SS-1004. Review the demand fallback, threshold and estimated cost. Draft an order, mark it ordered and enter a unique batch number and best-before date on receipt. Check PURCHASE_IN in Movements.
6. **2:35–3:00** Sign out using the arrow at the top right. Choose Cashier. The register opens directly. Visit /settings to demonstrate the access-denied screen.

Completing sales, processing returns and receiving orders change the local file. No funds move and no orders leave the application.
