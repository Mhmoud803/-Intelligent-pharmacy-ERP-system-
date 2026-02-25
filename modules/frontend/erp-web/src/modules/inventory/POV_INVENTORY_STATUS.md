# Inventory POV Status (Backend & Frontend)

Status for each Point of View requirement. **OK** = implemented; **Partial** = partly done; **Missing** = not implemented.

**Scope:** Backend = `com.erp.inventory` (and referenced shared/purchases where noted). Frontend = `modules/inventory` (noted only where relevant).

**Recent backend fixes:** Product get-by-name (`GET /api/products/by-name?name=`), product detail with stock + batches + primarySupplierId (`GET /api/products/{id}/detail`), product_audit_log table and logging on update, batch_transaction_log with financial loss on clearance, stock_level_transaction on create/update, inventory_alert table + GET/POST refresh/PATCH read, deficiency report API (`GET /api/inventory/deficiency-report`), FEFO API (`GET /api/batches/available-fefo`), validate-for-sale (`GET /api/batches/{id}/validate-for-sale`). RBAC still not enabled (auth is permitAll).

---

## 1. Product Management – Backend POV

| ID | Requirement | Status | Notes |
|----|-------------|--------|--------|
| **POV-INV-001** | API to retrieve product details by Product ID | **OK** | `GET /api/products/{productId}` (ProductController). |
| **POV-INV-002** | API to retrieve product details by Product Name | **OK** | `GET /api/products/by-name?name=...` returns first match by name (ignore case). |
| **POV-INV-003** | Product retrieval returns: metadata, category, pricing, safety stock, reorder, supplier ref, stock per location, batch info | **OK** | `GET /api/products/{productId}/detail` returns ProductDetailDto (product, primarySupplierId, stockPerLocation, batchSummary). |
| **POV-INV-004** | Role-based access control for product retrieval and updates | **Missing** | No `@PreAuthorize`; SecurityConfig is permitAll. Roles exist (e.g. INVENTORY_MANAGER); enable when auth is on. |
| **POV-INV-005** | Updating product information through a secured endpoint | **Partial** | `PATCH /api/products/{productId}` exists; RBAC not enabled (POV-INV-004). |
| **POV-INV-006** | Product updates recorded in audit log (user, timestamp, old/new values) | **OK** | product_audit_log table; ProductServiceImpl.updateProduct writes log (userIdentifier, action, oldValues, newValues, createdAt). |
| **POV-INV-007** | Validate product data: no negative prices, no negative stock thresholds, missing required fields | **OK** | CreateProductRequest / UpdateProductRequest use `@Min(0)` for cost, sellingPrice, safetyStockMin, reorderQuantity; name required. |

---

## 2. Batch Management – Backend POV

| ID | Requirement | Status | Notes |
|----|-------------|--------|--------|
| **POV-INV-008** | Batch entity linked to product and location | **OK** | Batch entity has product, location; BatchController CRUD and search. |
| **POV-INV-009** | Each batch contains: Batch ID, expiry date, quantity received, quantity remaining, status | **Partial** | Batch has id, expiryDate, quantity. **Missing:** explicit “quantity received” vs “quantity remaining” (only quantity); “status” is StockType (AVAILABLE, etc.), not a dedicated lifecycle status. |
| **POV-INV-010** | Record all batch movements in a batch transaction log table | **OK** | batch_transaction_log: CREATE/UPDATE/CLEAR with quantityBefore/After/Delta, userIdentifier, createdAt. |
| **POV-INV-011** | Inventory Manager approval required before batch clearance | **Missing** | Clearance is direct API call; no approval workflow. |
| **POV-INV-012** | Batch clearance: deduct quantity, record reason, log financial loss | **OK** | clearBatch sets clearanceReason, clearanceDate; batch_transaction_log records financialLossCents (cost × quantityToDeduct). |

---

## 3. Stock Management – Backend POV

| ID | Requirement | Status | Notes |
|----|-------------|--------|--------|
| **POV-INV-013** | Stock per location calculated dynamically from batch aggregation | **Partial** | StockLevel (location_stock_level) holds onHandQuantity per product/location; not derived from batch sum; batches are separate. |
| **POV-INV-014** | Prevent stock from becoming negative | **OK** | StockLevelServiceImpl rejects negative onHandQuantity on create/update. |
| **POV-INV-015** | Total inventory value = cost × quantity | **OK** | BatchRepository.totalInventoryValue() (JPQL sum); dashboard exposes it. |
| **POV-INV-016** | Low-stock alert when quantity below safety stock | **OK** | LowStockService + GET /api/inventory/low-stock; dashboard lowStockCount; frontend LowStockAlerts. |

---

## 4. Stocktaking – Backend POV

| ID | Requirement | Status | Notes |
|----|-------------|--------|--------|
| **POV-INV-017** | Create stocktaking records (location, products, date) | **Missing** | No stocktaking entity, API, or table. |
| **POV-INV-018** | Compare physical vs system quantity | **Missing** | No stocktaking, so no comparison. |
| **POV-INV-019** | Stock discrepancies generate adjustment transactions | **Missing** | No adjustment transaction flow. |
| **POV-INV-020** | Stock adjustments require approval before modifying system stock | **Missing** | No adjustment/approval flow. |

---

## 5. Deficiency & Near-Expiry – Backend POV

| ID | Requirement | Status | Notes |
|----|-------------|--------|--------|
| **POV-INV-021** | Detect near-expiry batches (configurable threshold) | **OK** | Dashboard: countByExpiryDateBetween(today, today.plusDays(nearExpiryDays)); param nearExpiryDays. |
| **POV-INV-022** | Detect stock-out products | **OK** | Low-stock list (below safety stock); can infer stock-out from zero quantity. |
| **POV-INV-023** | Generate deficiency reports programmatically | **OK** | GET /api/inventory/deficiency-report?nearExpiryDays=90 returns lowStockProducts, nearExpiryBatches, generatedAt. |

---

## 6. Replenishment – Backend POV

| ID | Requirement | Status | Notes |
|----|-------------|--------|--------|
| **POV-INV-024** | Create replenishment orders via API | **OK** | POST /api/inventory/replenishment-requests (CreateReplenishmentRequest); replenishment_request table. |
| **POV-INV-025** | Replenishment status: Draft, Approved, Sent, Received | **Partial** | replenishment_request has status (OPEN, etc.); full lifecycle (Draft/Approved/Sent/Received) not clearly defined in inventory module. |
| **POV-INV-026** | Integrate with demand forecasting for suggested quantities | **Missing** | No demand forecasting or suggested quantity logic. |
| **POV-INV-027** | Suggested replenishment orders require manager approval | **Missing** | No approval workflow for suggestions. |

---

## 7. Custom Fixed Orders – Backend POV

| ID | Requirement | Status | Notes |
|----|-------------|--------|--------|
| **POV-INV-028** | Support anticipatory/custom stock orders | **Missing** | No custom/anticipatory order entity or API in inventory. |
| **POV-INV-029** | Custom orders update reserved/anticipatory stock | **Missing** | No reserved/anticipatory stock or custom orders. |

---

## 8. Alerts – Backend POV

| ID | Requirement | Status | Notes |
|----|-------------|--------|--------|
| **POV-INV-030** | Expiry alerts when batch approaches expiry threshold | **OK** | inventory_alert table; POST /api/inventory/alerts/refresh creates NEAR_EXPIRY alerts. |
| **POV-INV-031** | Stock-out alerts when below reorder threshold | **OK** | Same refresh creates LOW_STOCK alerts. GET /api/inventory/alerts. |
| **POV-INV-032** | All alerts stored in a notification table | **OK** | inventory_alert (alertType, productId, batchId, message, readFlag, createdAt). GET/PATCH read. |

---

## 9. Warehouse Integration – Backend POV

| ID | Requirement | Status | Notes |
|----|-------------|--------|--------|
| **POV-INV-033** | Generate outgoing warehouse transactions | **Missing** | No outgoing warehouse transaction generation in inventory module. (Purchases has WarehouseRequest.) |
| **POV-INV-034** | Process incoming warehouse confirmations | **Missing** | No incoming confirmation handling in inventory. |
| **POV-INV-035** | All warehouse transactions logged | **Missing** | No warehouse transaction log in inventory. |

---

## 10. Reporting – Backend POV

| ID | Requirement | Status | Notes |
|----|-------------|--------|--------|
| **POV-INV-036** | Generate monthly inventory reports automatically | **Missing** | No scheduled report or monthly report API. |
| **POV-INV-037** | Reports: sales summary, turnover ratio, sell-through, expiry losses | **Missing** | No such report structure or endpoints. |
| **POV-INV-038** | On-demand report generation by date range | **Missing** | No date-range report API. |

---

## 11. Intelligence Layer – Backend POV

| ID | Requirement | Status | Notes |
|----|-------------|--------|--------|
| **POV-INV-039** | Demand forecasting for inventory planning | **Missing** | No forecasting logic. |
| **POV-INV-040** | Detect slow/fast-moving (ABC classification) | **Missing** | No ABC or movement classification. |
| **POV-INV-041** | Identify dead stock | **Missing** | No dead-stock detection. |
| **POV-INV-042** | Compute optimized reorder quantity | **Missing** | reorderQuantity is stored; no optimization logic. |

---

## 12. Security & Data Integrity – Backend POV

| ID | Requirement | Status | Notes |
|----|-------------|--------|--------|
| **POV-INV-043** | Role-based access control at API level | **Missing** | No RBAC (permitAll); roles exist in shared (INVENTORY_MANAGER, etc.). |
| **POV-INV-044** | Stock-changing operations create immutable transaction records | **OK** | stock_level_transaction on create/update (operationType, quantityBefore/After, userIdentifier). batch_transaction_log for batch changes. |
| **POV-INV-045** | Prevent sale from expired batches | **OK** | BatchService.validateBatchAvailableForSale(batchId) throws if expired or StockType.EXPIRED. GET /api/batches/{id}/validate-for-sale. |
| **POV-INV-046** | Enforce FEFO (First Expire First Out) | **OK** | GET /api/batches/available-fefo?productId=&locationId= returns batches ordered by expiry ASC (non-expired only). |

---

## Summary

| Category | OK | Partial | Missing |
|----------|----|---------|---------|
| 1. Product Management | 5 | 1 | 1 |
| 2. Batch Management | 3 | 1 | 1 |
| 3. Stock Management | 3 | 1 | 0 |
| 4. Stocktaking | 0 | 0 | 4 |
| 5. Deficiency & Near-Expiry | 3 | 0 | 0 |
| 6. Replenishment | 1 | 1 | 2 |
| 7. Custom Fixed Orders | 0 | 0 | 2 |
| 8. Alerts | 3 | 0 | 0 |
| 9. Warehouse Integration | 0 | 0 | 3 |
| 10. Reporting | 0 | 0 | 3 |
| 11. Intelligence Layer | 0 | 0 | 4 |
| 12. Security & Data Integrity | 3 | 0 | 1 |
| **Total** | **21** | **3** | **22** |

**Fully OK:** 21  
**Partial:** 3  
**Missing:** 22  

Frontend (`modules/inventory`) currently covers: product list/detail, dashboard stats, low-stock alerts, batches, stock levels, locations, categories, ingredients, measurement units. Gaps above are backend-focused; frontend can be extended once the corresponding backend POVs are implemented.
