# Inventory Module – Checklist Gap Analysis

Comparison of the current inventory frontend implementation against the [Inventory Module Verification Checklist](../docs/inventory_module_verification_checklist.md).

---

## 1. Product Management

### 1.1 View Product Information

| Requirement | Status | Notes |
|-------------|--------|-------|
| Search product by Name | Partial | Uses `search` param; backend expects `filter` – **fix needed** |
| Search product by Product ID | Missing | Backend only searches name, barcode, SKU – **backend change required** |
| Display Name | Done | ProductsList, ProductDetail |
| Display Category | Done | ProductsList, ProductDetail |
| Unit price | Done | sellingPrice in ProductsList, ProductDetail |
| Cost price | Partial | ProductDetail has cost; ProductsList doesn't show it |
| Batch information | Partial | Shown in StockManagement batches; not in ProductDetail |
| Expiry tracking status | Partial | Per-batch in StockManagement; not per product |
| Safety stock level | Done | ProductDetail has minSafetyStock |
| Reorder threshold | Done | ProductDetail has minCyclicStock, reorderQty |
| Supplier | Partial | Per batch; not primary supplier on product |
| Current stock per location | Partial | Stock levels tab; not in ProductDetail |
| Role-based access (Pharmacist/Inventory Manager) | Missing | No role checks in UI; routing by role only |

### 1.2 Update Product Information

| Requirement | Status | Notes |
|-------------|--------|-------|
| Edit product details | Done | ProductDetail form |
| Audit log for updates | Backend | Not visible in frontend |
| Maintain change history | Backend | Not visible in frontend |
| Validation for invalid/negative values | Partial | Basic alerts; no schema validation |
| Restrict sensitive fields to Inventory Manager | Missing | No role-based field restrictions |

---

## 2. Batch Management

### 2.1 Track Batch History

| Requirement | Status | Notes |
|-------------|--------|-------|
| View all batches per product | Done | StockManagement batches tab, BatchDetail |
| Track Batch ID | Done | BatchDetail, batches table |
| Track Expiry date | Done | Batches table, BatchDetail |
| Track Quantity received | Done | Batch quantity |
| Track Quantity remaining | Done | Batch quantity, shelf allocations |
| Track Location | Done | Batches table, BatchDetail |
| Movement history (transfer, sale, clearance) | Missing | No movement/audit UI in BatchDetail |
| Full audit log per batch | Missing | No audit log UI |

### 2.2 Clear Batch (Expired/Damaged)

| Requirement | Status | Notes |
|-------------|--------|-------|
| Inventory Manager approval | Missing | No clearance approval flow |
| Clearance reason recorded | Missing | No clearance UI |
| Quantity deducted | Backend | Depends on backend flow |
| Clearance in history | Missing | No movement history |
| Notification to pharmacist | Missing | No notification system |
| Financial loss recorded | Missing | No loss tracking UI |

---

## 3. Stock Management

### 3.1 View Stock Details per Location

| Requirement | Status | Notes |
|-------------|--------|-------|
| View products by Location ID | Partial | Stock levels tab; LocationsList exists but not in nav |
| Show aggregated batches | Partial | Batches tab; not per location summary |
| Quantity on hand | Done | Stock levels table |
| Total inventory value | Missing | Not calculated or displayed |
| Total asset value | Missing | Not displayed |
| Filter low stock | Done | LowStockAlerts page |
| Filter near expiry | Done | Batches tab expiry filters |
| Filter zero stock | Done | LowStockAlerts |

### 3.2 Safety Stock Management

| Requirement | Status | Notes |
|-------------|--------|-------|
| Define safety stock per product | Done | ProductDetail minSafetyStock |
| Automatic alert when below safety | Done | LowStockAlerts |
| Safety stock renewal workflow | Partial | Replenishment request only |
| Record movement after renewal | Backend | Not visible in UI |

---

## 4. Stocktaking (Physical Inventory)

### 4.1 & 4.2 – Create & View Stocktaking

| Requirement | Status | Notes |
|-------------|--------|-------|
| Create stocktaking | Missing | No UI; tables exist in DB |
| Record physical quantities | Missing | |
| Compare system vs physical | Missing | |
| Record discrepancies | Missing | |
| List/history/approval | Missing | Entire feature absent in frontend |

---

## 5. Deficiency & Near-Expiry Notebook

| Requirement | Status | Notes |
|-------------|--------|-------|
| List near-expiry products | Partial | Batches tab; no dedicated page |
| List stock-out products | Done | LowStockAlerts |
| Filter by expiry window | Partial | Batches expiryBefore filter |
| Filter by location | Done | LowStockAlerts, Batches |
| Export report (PDF/Excel) | Missing | No export in inventory module |

---

## 6. Replenishment Management

### 6.1 Manual Replenishment Order

| Requirement | Status | Notes |
|-------------|--------|-------|
| Create replenishment order | Done | LowStockAlerts “إنشاء طلب توريد” |
| Confirm quantities | Done | Manual quantity input |
| Send to warehouse | Missing | No send action |
| Track order status (Draft, Approved, Sent, Received) | Missing | No status display or tracking UI |

### 6.2 AI-Based Replenishment Suggestion

| Requirement | Status | Notes |
|-------------|--------|-------|
| Demand forecasting / AI | Missing | No AI features |
| Suggest products and quantities | Partial | suggestedReorderQty in low stock |
| Manager approval | Missing | No approval flow |
| Report / continuous learning | Missing | |

---

## 7. Custom Fixed Orders (Anticipatory Stock)

| Requirement | Status | Notes |
|-------------|--------|-------|
| Pharmacist creates custom order | Missing | No UI |
| Update anticipatory stock | Missing | |
| Link order to request | Missing | |
| Traceable stock impact | Missing | |

---

## 8. Expiry & Stock-Out Alerts

### 8.1 Expiry Alerts

| Requirement | Status | Notes |
|-------------|--------|-------|
| Configurable expiry threshold | Missing | Hardcoded logic |
| Automatic alert to manager | Missing | No push/notification system |
| Dashboard notification | Partial | Stats in StockManagement |
| Email/notification support | Missing | |

### 8.2 Stock-Out Alerts

| Requirement | Status | Notes |
|-------------|--------|-------|
| Detect below threshold | Done | LowStockAlerts |
| Alert inventory manager | Partial | Via LowStockAlerts page only |
| Add to replenishment queue | Done | Create replenishment request |

---

## 9. Warehouse Integration

| Requirement | Status | Notes |
|-------------|--------|-------|
| Create outgoing transaction | Missing | No transaction UI in inventory |
| Accept transaction from warehouse | Missing | |
| Update supply chain status | Missing | |
| Notify warehouse | Missing | |
| Full transaction logging | Missing | |

---

## 10. Reporting

### 10.1 Periodic Reports (Monthly)

| Requirement | Status | Notes |
|-------------|--------|-------|
| Auto-generated at month end | Missing | |
| Financial / Sales / Sell-through / Turnover | Missing | No reporting UI |
| Expiry losses | Missing | |
| Stock movement summary | Missing | |

### 10.2 On-Demand Reports

| Requirement | Status | Notes |
|-------------|--------|-------|
| Filter by date range/product/location | Missing | |
| Exportable (PDF/Excel) | Missing | No export in inventory |

---

## 11. Intelligence & Optimization Layer

| Requirement | Status | Notes |
|-------------|--------|-------|
| Demand forecasting | Missing | |
| Anomaly detection | Missing | |
| Predict expiry waste risk | Missing | |
| Smart reorder quantity | Partial | suggestedReorderQty |
| Dead stock / ABC analysis | Missing | |

---

## 12. Audit & Security

| Requirement | Status | Notes |
|-------------|--------|-------|
| Role-based access control | Partial | Routing by role; no per-feature checks |
| Log all actions | Backend | Not exposed in UI |
| Prevent direct stock manipulation | Partial | Stock level edit exists |
| Prevent negative stock | Backend | Validation on backend |

---

## 13. Data Integrity Rules

| Requirement | Status | Notes |
|-------------|--------|-------|
| No batch without expiry / FIFO/FEFO / etc. | Backend | Enforced in backend |

---

## 14. Performance & Scalability

| Requirement | Status | Notes |
|-------------|--------|-------|
| Pagination for large lists | Done | ProductsList, Batches |
| Indexed search | Backend | |
| Optimized stock calculations | Backend | |
| Efficient batch queries | Backend | |

---

## 15. UI/UX Requirements

| Requirement | Status | Notes |
|-------------|--------|-------|
| Inventory dashboard | Partial | Products list as landing; no summary dashboard |
| Display total products | Done | ProductsList KPI |
| Display low stock count | Done | LowStockAlerts |
| Display near expiry count | Done | StockManagement batches |
| Display total inventory value | Missing | Not shown |
| Color indicators (Red, Yellow, Green) | Done | Stock status, batch status, stock bars |

---

## Summary

| Category | Met | Partial | Missing |
|----------|-----|---------|--------|
| Product Management | 6 | 7 | 2 |
| Batch Management | 6 | 0 | 6 |
| Stock Management | 4 | 3 | 2 |
| Stocktaking | 0 | 0 | 12 |
| Deficiency Notebook | 1 | 2 | 2 |
| Replenishment | 3 | 1 | 6 |
| Custom Orders | 0 | 0 | 4 |
| Alerts | 2 | 3 | 4 |
| Warehouse Integration | 0 | 0 | 5 |
| Reporting | 0 | 0 | 9 |
| Intelligence | 0 | 1 | 6 |
| Audit & Security | 0 | 2 | 2 |
| Performance | 1 | 0 | 0 |
| UI/UX | 4 | 2 | 1 |

**Immediate frontend fixes:**
1. Fix products API params (`search` → `filter`, `pageSize` → `size`, category ID vs name).
2. Add Locations to sidebar navigation.
3. Add inventory summary dashboard (total products, low stock, near expiry, total value).
4. Add product search by ID (backend + frontend).
