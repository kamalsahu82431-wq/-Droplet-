# DROPLET AI – FULL BUSINESS ERP (Architecture)

**Company:** Srajan Mineral Water Dhuma  
**Brand:** Droplet 💧 — *Refreshing Every Moment*  
**Platform:** Native Android (Kotlin + Jetpack Compose + Material Design 3)  
**Language / Currency / Timezone:** Hindi (Primary) · INR (`₹`) · `Asia/Kolkata`

---

## 1. Three-Role Mobile Architecture

All three roles share a single zero-trust Cloud Firestore backend (`ai-studio-android-droplete-7e06b71d-9a58-47de-a332-5576146f4c45`) protected by Google Sign-In (`CredentialManager`) and Firebase App Check:

1. **एडमिन (Admin ERP)** — Protected by device-private salted SHA-256 passcode.
   - Modules: डैशबोर्ड (KPIs, Alerts Bell, Multi-Branch), ऑर्डर व ग्राहक, डिलीवरी प्रबंधन, प्लांट व स्टॉक, खाता-बही व मासिक PDF बिल, उत्पाद सूची, और हिंदी AI बिजनेस मैनेजर (`gemini-4-hydrogen` + `gemini-3.5-flash-lite` failover).
2. **ग्राहक (Customer App)** — Simple name + 10-digit mobile entry (no OTP friction), isolated per-user order requests (`customer_requests/{uid}/items`) and live Droplet catalog.
3. **डिलीवरी बॉय (Delivery Boy App)** — Dedicated ultra-simple mobile portal unlocked by selecting staff account + verifying salted SHA-256 4-digit PIN.
   - Shows assigned deliveries, Google Maps navigation, one-tap status updates, empty-can returns, local Photo Picker proof preview, and daily cash collected.

---

## 2. Automation Engine (Minimum Manual Work)

Whenever an order transitions to **`DELIVERED`** for the first time (`DropletRepository.advanceOrderStatus`), the app performs a single atomic Firestore batch:
1. Marks order `DELIVERED` with timestamp, `emptyCansReturned`, and `proofNote`.
2. **Auto-decrements** the product's `stockQty` safely (clamped `>= 0`).
3. **Auto-updates customer ledger:** adds `totalAmountInr` to `outstandingBalanceInr` if delivered unpaid/credit, and updates `emptyCansHeld` for returnable 20L cans (`+quantity - emptyCansReturned`).
4. **Auto-records** an idempotent `SALE` entry (`sale-{orderId}`) in the immutable `transactions` ledger when paid.
5. **Auto-writes** an immutable `audit_logs` record.

When a plant batch is logged (`recordDailyProduction`), the app atomically records the immutable `production_logs` entry and increments product `stockQty`.

Smart in-app alerts (`NotificationsSheet`) + optional local Android alerts (`NotificationHelper` with `POST_NOTIFICATIONS`) automatically surface:
- Pending / unassigned deliveries
- Low product & raw material stock
- Customer due balances & reorder candidates (≥3 empty cans)
- Daily production & wastage summaries

---

## 3. Billing, Payments & Reports

- **Immutable Financial Ledger:** Create-only `transactions` with `idempotencyKey` to prevent duplicate payments.
- **Account Report PDF:** One-tap A4 accounting & P&L export shared via `FileProvider`.
- **Customer Monthly Invoice PDF:** One-tap per-customer bill/statement generated from live orders and dues.
- **Payment Safety:** Live online payment gateways remain disabled pending explicit admin approval.

---

## 4. Security & Firestore Collections

| Collection | Purpose | Mutability |
| :--- | :--- | :--- |
| `/admins/{uid}` | Verified admin roster | Admin email only |
| `/users/{uid}` | Profiles & roles | Self contact edit; role locked |
| `/branches/{branchId}` | Multi-branch plants (`dhuma-main`+) | Admin CRUD |
| `/products/{productId}` | Configurable water SKUs & stock | Admin CRUD / auto-update |
| `/customers/{customerId}` | Customer PII, dues, empty cans | Admin CRUD / auto-update |
| `/orders/{orderId}` | Orders, staff assignment, proof | Admin CRUD |
| `/delivery_staff/{staffId}` | Staff roster & salted SHA-256 PIN | Admin CRUD |
| `/inventory/{itemId}` | Raw materials, bottles, caps, pouches | Admin CRUD |
| `/production_logs/{logId}` | Daily production & wastage | **Immutable** |
| `/transactions/{txnId}` | Sales, collections, expenses, supplier | **Immutable** |
| `/audit_logs/{logId}` | Audit trail | **Immutable** |
| `/customer_requests/{uid}/items/{id}` | Customer self-service order requests | Owner isolated |
| `/ai_chats/{uid}/messages/{id}` | Hindi AI Manager history | Owner isolated |
