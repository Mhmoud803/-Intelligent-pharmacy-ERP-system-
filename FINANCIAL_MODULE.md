# Financial Module Integration Architecture

## 1. Overview
The Smart Pharmacy ERP employs a **"Local-First, Push-to-Odoo"** architecture for its financial operations. Rather than building a complex, standalone double-entry accounting engine locally within the Spring Boot ecosystem, the system acts as an orchestration and tracking layer. All core accounting constraints, ledgers, and financial reports are exclusively handled natively by **Odoo v16/v17** using its robust `account.move` model.

This approach guarantees data integrity, offloads accounting compliance (e.g., IFRS rules), and ensures rapid development while retaining single-source-of-truth reliability.

---

## 2. The Dynamic Workflow (Procure-to-Pay)
When a physical delivery truck arrives at the pharmacy with inventory, the following highly-orchestrated sequence executes to ensure that stock levels and financial liabilities are strictly synchronized.

1. **Frontend Trigger (`POST /api/purchases/orders/{id}/receive`):** 
   The Warehouse Clerk or Purchases Officer clicks "Confirm Receipt" on the POS/Purchases Dashboard, providing exact received quantities, FEFO Expiry Dates, and Batch Numbers.
2. **Controller Layer:**
   `PurchaseOrderController` receives the `POReceiptDTO` and passes it to the `@Transactional` method `receivePO()` inside `PurchaseOrderService`.
3. **Inventory Update (Local):**
   `InventoryIntegrationService.addBatchesFromReceipt()` processes the DTO to physically append `Batch` records into the local PostgreSQL database, tying them to the designated `locationId`.
4. **Status Promotion (Local):**
   The PO's status is permanently updated to `COMPLETED`.
5. **Asynchronous Financial Push:**
   If the entire local transaction succeeds without raising any exceptions (like missing batches), the orchestrator triggers `@Async VendorBillSyncService.createVendorBillInOdoo(po)`.
6. **Odoo Vendor Bill Creation (XML-RPC):**
   The Odoo Sync Service transforms the local Purchase Order into an Odoo payload structure:
   - Sets `move_type` to `in_invoice`.
   - Links `partner_id` to the local supplier's pre-synchronized `odooSupplierId`.
   - Iterates over local `POReceiptItems` to construct `[0, 0, lineMap]` tuples for `invoice_line_ids`.
   - Executes the `create` method followed immediately by `action_post` to lock the Vendor Bill into Odoo ledgers.

> [!WARNING]
> Because `receivePO()` is annotated with `@Transactional`, if Step 3 fails (e.g., an invalid batch causes a Runtime Exception), the database transaction is fully rolled back, and the Async Odoo push in Step 5 is **never** invoked. This prevents orphaned financial liabilities in Odoo for inventory we do not actually possess locally.

---

## 3. Egyptian Localization & Tax Compliance (ETA)
Integrating with the Egyptian Tax Authority (ETA) e-invoicing system via Odoo requires strict structural mapping between our local databases and Odoo’s `res.partner` records.

### Supplier VAT Sync
Our `OdooSupplierSyncService` runs batch processes fetching `res.partner` records where `supplier_rank > 0`. We extract the Odoo `vat` field, sanitize it by stripping dashes and spaces, and align it against our local `Supplier.taxId` (رقم التسجيل الضريبي). If matched, the `odooSupplierId` is persisted locally. This guarantees that any generated Vendor Bill carries the exact ETA-registered supplier context.

### Egyptian Tax Mapping
When mapping lines from local POs to Odoo Vendor Bills, we pass over contextual Tax IDs. Odoo's Many2Many field requirement for `tax_ids` necessitates a specific tuple structure:

```java
// Many2Many Odoo Syntax: [6, 0, arrayOfIds]
lineMap.put("tax_ids", Arrays.asList(Arrays.asList(6, 0, localPo.getOdooTaxIds())));
```
By pushing these specific ID signatures during `action_post`, Odoo correctly calculates the VAT and withholding taxes, perfectly preparing the data payload for direct submission to the ETA e-invoicing portal natively.
