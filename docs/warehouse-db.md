# Warehouse Module – Database Layer

## Overview

The Warehouse module adds nine new tables to the ERP database.
They are created by Flyway migrations **V2** and **V3** and do **not** alter any
existing Inventory or Purchases tables.

---

## Tables

### Core Warehouse Tables (V2)

| Table | Purpose | PK |
|---|---|---|
| `warehouse` | Physical warehouse / storage location | `id` BIGSERIAL |
| `warehouse_transfer` | Transfer header between two warehouses | `id` BIGSERIAL |
| `transfer_item` | Line item within a warehouse transfer | `id` BIGSERIAL |
| `stock_transfer` | Simplified transfer quantity record | `id` BIGSERIAL |
| `movement` | Product-level movement log between warehouses | `id` BIGSERIAL |
| `reorder_level` | Per-product reorder threshold (UNIQUE on product_id) | `id` BIGSERIAL |

### Goods Receipt & Inspection Tables (V3)

| Table | Purpose | PK |
|---|---|---|
| `goods_receipt` | Inbound delivery record | `id` BIGSERIAL |
| `goods_receipt_line` | Line item per product/batch received | `id` BIGSERIAL |
| `inspection_record` | Quality inspection tied to a receipt | `id` BIGSERIAL |

---

## Relationships

```
warehouse  1──* warehouse_transfer  (source_warehouse_id / destination_warehouse_id)
warehouse  1──* stock_transfer      (source_warehouse_id / destination_warehouse_id)
warehouse  1──* movement            (source_warehouse_id / destination_warehouse_id, nullable SET NULL)
warehouse  1──* goods_receipt       (warehouse_id)

warehouse_transfer 1──* transfer_item       (warehouse_transfer_id, CASCADE)
goods_receipt      1──* goods_receipt_line   (goods_receipt_id, CASCADE)
goods_receipt      1──* inspection_record    (goods_receipt_id, CASCADE)

products ──< transfer_item       (product_id, RESTRICT)
products ──< movement            (product_id, RESTRICT)
products ──< reorder_level       (product_id, CASCADE, UNIQUE)
products ──< goods_receipt_line  (product_id, RESTRICT)

purchase_order ──< goods_receipt       (po_id, SET NULL)
supplier       ──< goods_receipt       (supplier_id, SET NULL)
users          ──< goods_receipt       (created_by_user_id, SET NULL)
users          ──< inspection_record   (inspected_by_user_id, SET NULL)
```

---

## Enums / Statuses

| Enum | Values | Storage |
|---|---|---|
| `TransferStatus` | PENDING, IN_TRANSIT, COMPLETED, CANCELLED | VARCHAR(30) + CHECK |
| `GoodsReceiptStatus` | PENDING, BLOCKED, RELEASED, REJECTED | VARCHAR(30) + CHECK |
| `InspectionStatus` | PENDING, PASSED, FAILED | VARCHAR(30) + CHECK |

**Status meanings for Goods Receipt:**

- `BLOCKED` → "Receive and Block Stock"
- `RELEASED` → "Release Stock"
- `REJECTED` → "Reject stock / return initiation"

---

## Indexes

| Table | Indexed Column(s) | Type |
|---|---|---|
| `warehouse` | `name` | UNIQUE constraint |
| `warehouse_transfer` | `source_warehouse_id` | B-tree |
| `warehouse_transfer` | `destination_warehouse_id` | B-tree |
| `warehouse_transfer` | `status` | B-tree |
| `transfer_item` | `warehouse_transfer_id` | B-tree |
| `transfer_item` | `product_id` | B-tree |
| `movement` | `product_id` | B-tree |
| `movement` | `source_warehouse_id` | B-tree |
| `movement` | `destination_warehouse_id` | B-tree |
| `reorder_level` | `product_id` | UNIQUE constraint |
| `goods_receipt` | `warehouse_id` | B-tree |
| `goods_receipt` | `po_id` | B-tree |
| `goods_receipt` | `status` | B-tree |
| `goods_receipt_line` | `goods_receipt_id` | B-tree |
| `goods_receipt_line` | `product_id` | B-tree |
| `inspection_record` | `goods_receipt_id` | B-tree |
| `inspection_record` | `status` | B-tree |

---

## Java Packages

| Layer | Package |
|---|---|
| Entities | `com.erp.warehouse.domain` |
| Enums | `com.erp.warehouse.enums` |
| Repositories | `com.erp.warehouse.repo` |

---

## Entities → SQL Column Mapping

### warehouse

| Java field | DB column | Type | Notes |
|---|---|---|---|
| `id` | `id` | BIGSERIAL PK | |
| `name` | `name` | VARCHAR(100) | UNIQUE NOT NULL |
| `location` | `location` | VARCHAR(255) | nullable |
| `capacity` | `capacity` | INTEGER | nullable |

### goods_receipt

| Java field | DB column | Type | Notes |
|---|---|---|---|
| `id` | `id` | BIGSERIAL PK | |
| `purchaseOrder` | `po_id` | BIGINT FK | → purchase_order(po_id), SET NULL |
| `supplier` | `supplier_id` | BIGINT FK | → supplier(supplier_id), SET NULL |
| `warehouse` | `warehouse_id` | BIGINT FK | → warehouse(id), NOT NULL, RESTRICT |
| `createdBy` | `created_by_user_id` | BIGINT FK | → users(user_id), SET NULL |
| `status` | `status` | VARCHAR(30) | CHECK constraint |
| `receivedAt` | `received_at` | TIMESTAMP | NOT NULL |
| `createdAt` | `created_at` | TIMESTAMP | NOT NULL |

### inspection_record

| Java field | DB column | Type | Notes |
|---|---|---|---|
| `id` | `id` | BIGSERIAL PK | |
| `goodsReceipt` | `goods_receipt_id` | BIGINT FK | → goods_receipt(id), CASCADE |
| `status` | `status` | VARCHAR(30) | CHECK constraint |
| `inspectedBy` | `inspected_by_user_id` | BIGINT FK | → users(user_id), SET NULL |
| `inspectedAt` | `inspected_at` | TIMESTAMP | nullable |
| `notes` | `notes` | TEXT | nullable |

---

## Migration Files

| File | Description |
|---|---|
| `V1__create_rfq_quotation_tables.sql` | (pre-existing) RFQ quotation tables |
| `V2__create_warehouse_tables.sql` | Core warehouse tables (6 tables) |
| `V3__create_goods_receipt_tables.sql` | Goods receipt & inspection tables (3 tables) |

---

## Notes

- All tables use `BIGSERIAL` primary keys with `GenerationType.IDENTITY`.
- All PK columns are named `id` (except where noted).
- Statuses are stored as `VARCHAR(30)` with SQL `CHECK` constraints – not Postgres ENUM types.
- Foreign keys reference existing `products`, `purchase_order`, `supplier`,
  and `users` tables without modifying them.
- The legacy `"GoodReciept"`, `"QualityInspection"`, `"Stock_transfers"`,
  and `"Stock_Transfer_Items "` tables remain untouched; the new tables
  provide a clean, normalised alternative for the warehouse module.
- No controllers, services, or UI have been created — only the database layer.
