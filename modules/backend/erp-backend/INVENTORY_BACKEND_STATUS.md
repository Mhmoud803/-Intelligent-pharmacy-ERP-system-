# Inventory Backend – Work Done & Next Work

This document summarizes **inventory backend** work completed in this codebase and what is left for **other teams** (frontend, warehouse, purchases, AI/intelligence). It is intended for cross-team handoff.

---

## 1. Work completed (inventory backend)

### 1.1 RBAC (POV-INV-004 / POV-INV-043)

- **SecurityConfig**
  - All inventory API paths require **authenticated** users:  
    `/api/products/**`, `/api/batches/**`, `/api/categories/**`, `/api/ingredients/**`, `/api/locations/**`, `/api/measurement-units/**`, `/api/stock-levels/**`, `/api/inventory/**`, `/api/shelves/**` (and batch-shelf allocations under `/api/batches/{id}/shelves`).
  - Method security enabled: `@EnableMethodSecurity(prePostEnabled = true)`.
- **Controllers**
  - All inventory controllers use `@PreAuthorize`:
    - **Read** (search, get, list, dashboard, low-stock, alerts): `hasAnyRole('INVENTORY_VIEW','INVENTORY_MANAGER')`.
    - **Write** (create, update, delete, clear batch, refresh alerts, status updates): `hasRole('INVENTORY_MANAGER')`.
- **Roles**
  - `ROLE_INVENTORY_VIEW` – read-only inventory.
  - `ROLE_INVENTORY_MANAGER` – full inventory CRUD and operations.
- **Tests**
  - Integration tests use `@WithMockUser(roles = "INVENTORY_MANAGER")`.
  - `ProductControllerSecurityTest` checks unauthenticated access returns 401.

**For auth/frontend:** Ensure JWT or session supplies authorities with `ROLE_INVENTORY_VIEW` and/or `ROLE_INVENTORY_MANAGER` (role names as above). Non-authenticated calls to these paths will get **401 Unauthorized**.

---

### 1.2 Supplier reference on product (POV-INV-003)

- **ProductDto**
  - Added: `preferredSupplierId` (Integer), `preferredSupplierName` (String). Both optional.
- **Product entity**
  - Added: `preferred_supplier_id` (Integer, nullable). No FK in inventory schema; can reference external supplier.
- **CreateProductRequest / UpdateProductRequest**
  - Added: optional `preferredSupplierId`.
- **ProductMapper**
  - Maps `preferredSupplierId`; `preferredSupplierName` is left `null` (can be filled by supplier service if needed).
- **ProductServiceImpl**
  - Create/update set `product.setPreferredSupplierId(request.preferredSupplierId())` when provided.

**Schema:** Add column to `products` if not present:

```sql
ALTER TABLE products ADD COLUMN IF NOT EXISTS preferred_supplier_id INTEGER;
```

---

### 1.3 STOCK_OUT alert type (POV-INV-022)

- **InventoryAlertServiceImpl.refreshAlerts**
  - When building alerts from low-stock list, if `currentStock == 0`, alert type is set to **`STOCK_OUT`** with message `"Stock out: {productName} (on hand: 0)"`.
  - Otherwise remains **`LOW_STOCK`** with existing message.
- **InventoryAlert** entity already supports any `alert_type` string (e.g. `LOW_STOCK`, `NEAR_EXPIRY`, `STOCK_OUT`).

**For frontend:** Alerts list can show a distinct badge or filter for `alertType === "STOCK_OUT"`.

---

### 1.4 Replenishment status transitions (POV-INV-025)

- **Allowed transitions** (enforced in backend):
  - **DRAFT** or **OPEN** → **APPROVED** | **REJECTED** | **CLOSED** | **CANCELLED**
  - **APPROVED** → **SENT**
  - **SENT** → **RECEIVED**
- **New API**
  - `PATCH /api/inventory/replenishment-requests/{id}/status`  
  - Body: `{ "status": "APPROVED" }` (or SENT, RECEIVED, etc.).
  - Returns updated `ReplenishmentRequestDto`. Invalid transition → **409 Conflict**.
- **LowStockService**
  - `updateReplenishmentStatus(Long id, String newStatus)` with transition checks.
- **DTO**
  - `UpdateReplenishmentStatusRequest(String status)` with validation pattern.

**Schema (PostgreSQL):** The `generic_status_t` enum must include **SENT** and **RECEIVED** for the full workflow. A migration script is provided:

- `scripts/add_replenishment_status_values.sql` – adds `SENT` and `RECEIVED` to `generic_status_t` if missing.

Run it after `create_replenishment_request_table.sql` if you use SENT/RECEIVED.

---

### 1.5 Batch deletion audit log (POV-INV-044)

- **BatchServiceImpl.delete**
  - Before deleting a batch, a **BatchTransactionLog** row is created:
    - `operationType = "DELETE"`
    - `quantityBefore` = batch quantity, `quantityAfter` = null, `quantityDelta` = -quantity
    - `userIdentifier` from security context (or `"system"`).
  - Then the batch is deleted.

All batch lifecycle events (CREATE, UPDATE, CLEAR, DELETE) are now logged in `batch_transaction_log`.

---

## 2. API summary (inventory)

| Area            | Base path                          | Auth                    |
|----------------|------------------------------------|-------------------------|
| Products       | `/api/products`                    | Authenticated + roles   |
| Batches        | `/api/batches`                     | Authenticated + roles   |
| Categories     | `/api/categories`                  | Authenticated + roles   |
| Ingredients    | `/api/ingredients`                 | Authenticated + roles   |
| Locations      | `/api/locations`                   | Authenticated + roles   |
| Measurement units | `/api/measurement-units`        | Authenticated + roles   |
| Stock levels   | `/api/stock-levels`                | Authenticated + roles   |
| Shelves        | `/api/locations/{id}/shelves`, `/api/shelves/{id}` | Authenticated + roles |
| Batch–shelf allocations | `/api/batches/{batchId}/shelves` | Authenticated + roles |
| Low stock & replenishment | `/api/inventory/low-stock`, `/api/inventory/replenishment-requests`, etc. | Authenticated + roles |
| Alerts         | `/api/inventory/alerts`, `/api/inventory/alerts/refresh` | Authenticated + roles |
| Dashboard      | `/api/inventory/dashboard/stats`   | Authenticated + roles   |

OpenAPI (Swagger): `/v3/api-docs`, `/v3/api-docs/inventory`, `/swagger-ui.html`.

---

## 3. Next work (for other teams / later sprints)

These items are **not** implemented in the inventory backend (or only partially) and are left for other teams or future backend work.

| ID / Area | Description | Owner / notes |
|-----------|-------------|----------------|
| **POV-INV-017–020** | Stocktaking subsystem (entities, service, controller, approval workflow) | Backend + frontend |
| **POV-INV-011** | Approval workflow for batch clearance (e.g. clear must be approved) | Backend + possibly workflow team |
| **POV-INV-033–035** | Warehouse integration (outgoing/incoming transactions, sync with warehouse module) | Backend warehouse + inventory |
| **POV-INV-036–038** | Advanced reporting (monthly, turnover, date-range reports) | Backend reporting + frontend |
| **POV-INV-039–042** | Intelligence layer (forecasting, ABC, dead stock, EOQ) | **AI / other team** – explicitly out of scope for inventory backend owner |
| **POV-INV-028–029** | Custom fixed orders and reserved stock | Backend + frontend |

---

## 4. Schema and config notes

- **Database**
  - Default DB: PostgreSQL `pharmacy`. Use `SPRING_DATASOURCE_*` env vars to override URL/username/password.
  - Scripts: `scripts/create-db.sh`, `create_replenishment_request_table.sql`, `scripts/add_replenishment_status_values.sql`.
- **Products table**
  - Add `preferred_supplier_id` if not present (see §1.2).
- **Replenishment**
  - For full status workflow (APPROVED → SENT → RECEIVED), run `scripts/add_replenishment_status_values.sql`.
- **Tests**
  - Profile `test` uses H2; integration tests use `@WithMockUser(roles = "INVENTORY_MANAGER")` for secured endpoints.

---

## 5. File locations (inventory backend)

- **Controllers:** `com.erp.inventory.controller.*`
- **Services:** `com.erp.inventory.service.*`, `com.erp.inventory.service.impl.*`
- **DTOs:** `com.erp.inventory.dto.*`
- **Entities:** `com.erp.inventory.entity.*`
- **Security:** `com.erp.auth.config.SecurityConfig` (inventory paths and method security)
- **Scripts:** `scripts/create-db.sh`, `scripts/add_replenishment_status_values.sql`

If you need more detail on a specific endpoint or role, use the OpenAPI JSON or the controller/mapper code in the above packages.


---

# Inventory Module – Backend POV Verification Document

---

# 1. Product Management – Backend POV

### POV-INV-001

The system shall expose an API endpoint to retrieve product details by Product ID.

### POV-INV-002

The system shall expose an API endpoint to retrieve product details by Product Name.

### POV-INV-003

The product retrieval endpoint shall return:

* Product metadata
* Category
* Pricing (cost & selling)
* Safety stock level
* Reorder threshold
* Supplier reference
* Stock per location
* Batch information

### POV-INV-004

The system shall enforce role-based access control for product retrieval and updates.

### POV-INV-005

The system shall allow updating product information through a secured endpoint.

### POV-INV-006

All product updates shall be recorded in an audit log table including:

* User ID
* Timestamp
* Old values
* New values

### POV-INV-007

The system shall validate product data to prevent:

* Negative prices
* Negative stock thresholds
* Missing required fields

---

# 2. Batch Management – Backend POV

### POV-INV-008

The system shall maintain a batch entity linked to product and location.

### POV-INV-009

Each batch shall contain:

* Batch ID (unique)
* Expiry date
* Quantity received
* Quantity remaining
* Status

### POV-INV-010

The system shall record all batch movements in a batch transaction log table.

### POV-INV-011

The system shall require Inventory Manager approval before batch clearance.

### POV-INV-012

Batch clearance shall:

* Deduct remaining quantity
* Record clearance reason
* Log financial loss

---

# 3. Stock Management – Backend POV

### POV-INV-013

The system shall calculate stock per location dynamically based on batch aggregation.

### POV-INV-014

The system shall prevent stock from becoming negative.

### POV-INV-015

The system shall calculate total inventory value based on cost price × quantity.

### POV-INV-016

The system shall trigger a low-stock alert when quantity falls below safety stock level.

---

# 4. Stocktaking – Backend POV

### POV-INV-017

The system shall allow creation of stocktaking records including location, products, and date.

### POV-INV-018

The system shall compare physical quantity against system quantity.

### POV-INV-019

Stock discrepancies shall generate adjustment transactions.

### POV-INV-020

Stock adjustments shall require approval before modifying system stock.

---

# 5. Deficiency & Near-Expiry – Backend POV

### POV-INV-021

The system shall automatically detect near-expiry batches based on configurable threshold.

### POV-INV-022

The system shall automatically detect stock-out products.

### POV-INV-023

The system shall generate deficiency reports programmatically.

---

# 6. Replenishment – Backend POV

### POV-INV-024

The system shall allow creation of replenishment orders via API.

### POV-INV-025

Replenishment orders shall support status transitions:

* Draft
* Approved
* Sent
* Received

### POV-INV-026

The system shall integrate with demand forecasting logic to suggest replenishment quantities.

### POV-INV-027

Suggested replenishment orders shall require manager approval.

---

# 7. Custom Fixed Orders – Backend POV

### POV-INV-028

The system shall support creation of anticipatory/custom stock orders.

### POV-INV-029

Custom orders shall update reserved or anticipatory stock values.

---

# 8. Alerts – Backend POV

### POV-INV-030

The system shall trigger expiry alerts when a batch approaches expiry threshold.

### POV-INV-031

The system shall trigger stock-out alerts when quantity falls below reorder threshold.

### POV-INV-032

All alerts shall be stored in a notification table.

---

# 9. Warehouse Integration – Backend POV

### POV-INV-033

The system shall generate outgoing warehouse transactions.

### POV-INV-034

The system shall process incoming warehouse confirmations.

### POV-INV-035

All warehouse transactions shall be logged.

---

# 10. Reporting – Backend POV

### POV-INV-036

The system shall generate monthly inventory reports automatically.

### POV-INV-037

Reports shall include:

* Sales summary
* Inventory turnover ratio
* Sell-through rate
* Expiry losses

### POV-INV-038

The system shall allow on-demand report generation by date range.

---

# 11. Intelligence Layer – Backend POV

### POV-INV-039

The system shall implement demand forecasting for inventory planning.

### POV-INV-040

The system shall detect slow-moving and fast-moving products (ABC classification).

### POV-INV-041

The system shall identify dead stock.

### POV-INV-042

The system shall compute optimized reorder quantity.

---

# 12. Security & Data Integrity – Backend POV

### POV-INV-043

The system shall enforce role-based access control at API level.

### POV-INV-044

All stock-changing operations shall create immutable transaction records.

### POV-INV-045

The system shall prevent sale from expired batches.

### POV-INV-046

The system shall enforce FEFO (First Expire First Out).