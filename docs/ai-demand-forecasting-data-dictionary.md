# 📊 AI Demand Forecasting — Data Dictionary

> **Project:** Intelligent Pharmacy ERP System  
> **Database:** PostgreSQL (`pharmacy`)  
> **Last Updated:** 2026-02-19  
> **Audience:** Data Scientists, ML Engineers, Backend Developers

---

## Table of Contents

1. [Overview](#1-overview)
2. [Product Master Data](#2-product-master-data) — `products`, `categories`, `product_category`
3. [Inventory & Stock Levels](#3-inventory--stock-levels) — `batches`, `location_stock_level`, `location`
4. [Point of Sale (POS)](#4-point-of-sale-pos) — `sale_transaction`, `sale_transaction_item`
5. [Procurement & Supply Chain](#5-procurement--supply-chain) — `purchase_order`, `PO_items`, `Supplier`, `Supplier_Product`, `replenishment_request`, `SupplierPerformace`
6. [Forecast Output](#6-forecast-output) — `Purchase_Forecast`
7. [Entity Relationship Map](#7-entity-relationship-map)

---

## 1. Overview

Out of the 30+ tables in the pharmacy ERP database, **14 tables** are directly relevant for the AI demand forecasting model:

| Domain | Tables | AI Role |
|--------|--------|---------|
| **Product Master** | `products`, `categories`, `product_category` | Feature dimensions — *what* is being sold |
| **Inventory & Stock** | `batches`, `location_stock_level`, `location` | Current-state & historical signals — *how much* is available and where |
| **Point of Sale** | `sale_transaction`, `sale_transaction_item` | ⭐ **Ground-truth demand** — actual customer sales with timestamps |
| **Procurement** | `purchase_order`, `PO_items`, `replenishment_request` | Historical demand proxy — *what was ordered and when* |
| **Supplier** | `Supplier`, `Supplier_Product`, `SupplierPerformace` | Supply-side features — lead times, reliability, constraints |
| **Forecast Output** | `Purchase_Forecast` | Model prediction target table |

---

## 2. Product Master Data


### 2.1 `products`

> *The central product catalog. Every demand signal links back here via `product_id`.*

| Column | Data Type | Description | Example | AI Relevance |
|--------|-----------|-------------|---------|--------------|
| `product_id` | `Integer` (PK, auto-increment) | Unique product identifier | `42` | **Join key** — links all transactional tables |
| `name` | `VARCHAR(40)` | Commercial/brand name | `"Amoxicillin 500mg"` | Product grouping |
| `barcode` | `VARCHAR(130)` | EAN/UPC barcode | `"6221033012345"` | External identifier |
| `sku` | `VARCHAR(64)` | Internal Stock Keeping Unit code | `"AMX-500-TAB-30"` | Unique tracking reference |
| `scientific_name` | `VARCHAR(40)` | INN / generic pharmaceutical name | `"Amoxicillin"` | ⭐ Cross-brand demand aggregation |
| `description` | `VARCHAR(255)` | Free-text product description | `"Broad-spectrum antibiotic"` | NLP feature extraction |
| `cost` | `Integer` | Purchase/acquisition cost (base currency units) | `150` | ⭐ Price elasticity signals |
| `selling_price` | `Integer` | Retail selling price (base currency units) | `250` | ⭐ Revenue forecasting, price sensitivity |
| `is_drug` | `Boolean` | Whether the product is a pharmaceutical drug | `true` | ⭐ Segment-level demand patterns |
| `controlled_substance` | `Boolean` | Regulated/controlled substance flag | `false` | ⭐ Regulatory demand caps |
| `manufacturer` | `VARCHAR(100)` | Manufacturing company name | `"Pharco"` | Brand-level demand trends |
| `strength` | `VARCHAR(50)` | Drug strength/concentration | `"500mg"` | Dose-level demand split |
| `measurement_unit_id` | `Integer` (FK → `measurement_units.m_id`) | Unit of measure reference | `3` | Quantity normalization |

**Primary Key:** `product_id`

---

### 2.2 `categories`

> *Product classification. Enables category-level demand aggregation and seasonal pattern detection.*

| Column | Data Type | Description | Example | AI Relevance |
|--------|-----------|-------------|---------|--------------|
| `cat_id` | `Integer` (PK, auto-increment) | Unique category identifier | `5` | Join key |
| `name` | `VARCHAR(100)` | Category name | `"Antibiotics"` | ⭐ **Categorical feature** — seasonal demand varies by category |
| `description` | `Text` | Detailed category description | `"Anti-infective medicines"` | Context |

**Primary Key:** `cat_id`

---

### 2.3 `product_category` *(Junction Table)*

> *Many-to-many link between products and their categories.*

| Column | Data Type | Description | Example |
|--------|-----------|-------------|---------|
| `product_id` | `Integer` (PK, FK → `products.product_id`) | Product reference | `42` |
| `category_id` | `Integer` (PK, FK → `categories.cat_id`) | Category reference | `5` |

**Composite Primary Key:** (`product_id`, `category_id`)

---

## 3. Inventory & Stock Levels

### 3.1 `batches`

> *Every physical inventory unit exists as part of a batch. Critical time-series source — receiving dates provide inbound flow rate, quantity deltas reveal consumption.*

| Column | Data Type | Description | Example | AI Relevance |
|--------|-----------|-------------|---------|--------------|
| `batch_id` | `Integer` (PK, auto-increment) | Unique batch identifier | `1001` | Join key |
| `product_id` | `Integer` (FK → `products.product_id`, NOT NULL) | Product this batch belongs to | `42` | ⭐ Links batch quantities to products |
| `location_id` | `Integer` (FK → `location.location_id`, NOT NULL) | Storage location | `3` | ⭐ Location-level demand patterns |
| `stock_type` | `VARCHAR(255)` | Stock classification | `"AVAILABLE"` | ⭐ Filter to usable stock only |
| `quantity` | `Integer` | Current quantity in this batch | `200` | ⭐ **Primary inventory signal** |
| `batch_number` | `VARCHAR(50)` | Manufacturer's batch reference | `"BN-2025-0456"` | Traceability |
| `cost` | `Integer` | Acquisition cost per unit | `120` | Cost trend analysis |
| `supplier_id` | `Integer` | Supplier who provided this batch | `7` | Supplier linkage |
| `manufacturing_date` | `Date` | Date of manufacture | `2025-06-15` | Shelf-life calculation |
| `expiry_date` | `Date` | Expiration date | `2027-06-15` | ⭐ **Expiry-driven demand urgency** — clearance patterns |
| `receiving_date` | `Date` | Date the batch was received in inventory | `2025-07-01` | ⭐ **Time-series anchor** — inbound flow rate |
| `alert_date` | `Date` | Date to trigger near-expiry alert | `2027-03-15` | Clearance window feature |
| `clearance_date` | `Date` | Date batch entered clearance/markdown | `2027-04-01` | Markdown demand spike detection |
| `parent_batch_id` | `Integer` (FK → `batches.batch_id`, self-ref) | Parent batch (for splits) | `998` | Batch genealogy |

**Primary Key:** `batch_id`  
**Foreign Keys:** `product_id` → `products`, `location_id` → `location`, `parent_batch_id` → `batches`  
**Stock Type Enum:** `AVAILABLE` | `SELLABLE` | `DAMAGED` | `EXPIRED` | `QUARANTINE`

---

### 3.2 `location_stock_level`

> *Aggregated snapshot of stock per product per location. Fastest way to get current inventory positions.*

| Column | Data Type | Description | Example | AI Relevance |
|--------|-----------|-------------|---------|--------------|
| `id` | `Integer` (PK, auto-increment) | Row identifier | `501` | — |
| `product_id` | `Integer` (FK → `products.product_id`) | Product reference | `42` | Join key |
| `location_id` | `Integer` (FK → `location.location_id`) | Location reference | `3` | ⭐ Location-specific stock snapshots |
| `stock_type` | `VARCHAR(13)` | Type of stock | `"AVAILABLE"` | Filter dimension |
| `on_hand_quantity` | `Integer` | Current on-hand quantity | `350` | ⭐ **Key inventory feature** — delta over time = consumption rate |
| `dispatch_method` | `VARCHAR(50)` | How stock is dispatched (FIFO, FEFO, etc.) | `"FEFO"` | Dispatch policy feature |

**Primary Key:** `id`

---

### 3.3 `location`

> *Physical and logical storage locations in the pharmacy network. Dimension table for location-level forecasting.*

| Column | Data Type | Description | Example | AI Relevance |
|--------|-----------|-------------|---------|--------------|
| `location_id` | `Integer` (PK, auto-increment) | Unique location identifier | `3` | ⭐ Join key for location-level forecasting |
| `location_name` | `VARCHAR(50)`, NOT NULL | Human-readable name | `"Downtown Pharmacy"` | Location label |
| `location_type` | `VARCHAR(20)`, NOT NULL | Type classification | `"PHARMACY"` | ⭐ **Segment by channel** — pharmacy vs. warehouse demand differs |
| `is_direct_to_main` | `Boolean` | Can order directly from main warehouse | `true` | Supply chain topology |
| `address` | `VARCHAR(255)` | Physical address | `"123 Main St"` | Geographic demand features |
| `status` | `VARCHAR(20)` | Operational status | `"ACTIVE"` | Filter inactive locations |
| `parent_location_id` | `Integer` (FK → `location.location_id`, self-ref) | Parent in location hierarchy | `1` | Hierarchical aggregation |

**Primary Key:** `location_id`  
**Location Type Enum:** `WAREHOUSE` | `STORE` | `PHARMACY` | `BRANCH` | `ZONE` | `SECTION`  
**Status Enum:** `ACTIVE` | `INACTIVE` | `MAINTENANCE` | `CLOSED`

---

## 4. Point of Sale (POS)

### 4.1 `sale_transaction`

> *POS receipt header. Each sale at a pharmacy/branch produces one record. The `transaction_timestamp` is the single most valuable field for demand forecasting — it records exactly when customer demand occurred.*

| Column | Data Type | Description | Example | AI Relevance |
|--------|-----------|-------------|---------|--------------|
| `sale_id` | `BigInt` (PK, auto-increment) | Unique sale/receipt identifier | `10001` | Join key |
| `location_id` | `Integer` (FK → `location.location_id`, NOT NULL) | Store/branch where sale occurred | `3` | ⭐ **Location-level demand** — which branches sell what |
| `cashier_id` | `Integer` (FK → `users.user_id`) | Employee who processed the sale | `15` | — |
| `payment_method` | `VARCHAR(20)`, NOT NULL | How the customer paid | `"CASH"` | Payment-mix analytics |
| `status` | `VARCHAR(20)`, NOT NULL | Transaction lifecycle status | `"COMPLETED"` | ⭐ Filter to COMPLETED; REFUNDED inverts demand |
| `total_amount` | `Numeric(12,2)`, NOT NULL | Gross amount before discount | `750.00` | Revenue signal |
| `discount` | `Numeric(12,2)` | Transaction-level discount | `50.00` | Promotion/price sensitivity |
| `net_amount` | `Numeric(12,2)`, NOT NULL | Final amount after discount | `700.00` | Actual revenue |
| `transaction_timestamp` | `Timestamp`, NOT NULL | Exact date & time of sale | `2026-02-19 14:32:00` | ⭐ **Primary time-series key for demand forecasting** |
| `notes` | `Text` | Optional transaction notes | `"Insurance claim #123"` | — |

**Primary Key:** `sale_id`  
**Foreign Keys:** `location_id` → `location`, `cashier_id` → `users`  
**Status Enum:** `COMPLETED` | `REFUNDED` | `VOIDED`  
**Payment Method Enum:** `CASH` | `CREDIT_CARD` | `DEBIT_CARD` | `INSURANCE` | `MOBILE_PAYMENT`

---

### 4.2 `sale_transaction_item`

> *Individual products sold within a transaction. This is the most important table for demand forecasting — each row is a concrete, timestamped demand event at the product × location level.*

| Column | Data Type | Description | Example | AI Relevance |
|--------|-----------|-------------|---------|--------------|
| `sale_item_id` | `BigInt` (PK, auto-increment) | Line item identifier | `50001` | — |
| `sale_id` | `BigInt` (FK → `sale_transaction.sale_id`, NOT NULL) | Parent sale receipt | `10001` | ⭐ Join to get timestamp & location |
| `product_id` | `Integer` (FK → `products.product_id`, NOT NULL) | Product sold | `42` | ⭐ **Product-level demand** |
| `batch_id` | `Integer` (FK → `batches.batch_id`) | Batch the units were taken from | `1001` | Inventory traceability |
| `quantity_sold` | `Integer`, NOT NULL | Number of units sold | `3` | ⭐ **Ground-truth demand quantity** |
| `unit_price` | `Numeric(10,2)`, NOT NULL | Price per unit at time of sale | `250.00` | ⭐ Price-at-sale for elasticity analysis |
| `discount` | `Numeric(10,2)` | Line-level discount | `0.00` | Promotion impact |
| `line_total` | `Numeric(12,2)`, NOT NULL | Total for this line (qty × price − discount) | `750.00` | Revenue per product |

**Primary Key:** `sale_item_id`  
**Foreign Keys:** `sale_id` → `sale_transaction` (CASCADE), `product_id` → `products` (RESTRICT), `batch_id` → `batches` (SET NULL)

---

## 5. Procurement & Supply Chain

### 5.1 `purchase_order`

> *Historical purchase orders — the primary demand fulfillment signal. What was ordered from suppliers and when.*

| Column | Data Type | Description | Example | AI Relevance |
|--------|-----------|-------------|---------|--------------|
| `po_id` | `BigInt` (PK, auto-increment) | Purchase order identifier | `101` | Join key |
| `po_number` | `VARCHAR(255)` | Human-readable PO number | `"PO-1001"` | Reference |
| `order_date` | `Date` | Date the order was placed | `2025-10-15` | ⭐ **Time-series anchor** — ordering cadence |
| `expected_date` | `Date` | Expected delivery date | `2025-10-22` | ⭐ Lead time = `expected_date − order_date` |
| `supplier_id` | `Integer` (FK → `Supplier.supplier_id`) | Supplier fulfilling the order | `7` | Supplier segmentation |
| `requested_by` | `Integer` (FK → `Users.user_id`) | User who initiated the PO | `15` | — |
| `status` | `VARCHAR(255)` | Order lifecycle status | `"COMPLETED"` | ⭐ Filter to COMPLETED for training data |
| `total_amount` | `Integer` | Total order value (base currency units) | `15000` | Order value trends |

**Primary Key:** `po_id`  
**Status Enum:** `PENDING` | `APPROVED` | `CONVERTED` | `CANCELLED` | `COMPLETED`

---

### 5.2 `PO_items`

> *Line items within purchase orders. Granular product × quantity × price for every purchase — the strongest demand proxy.*

| Column | Data Type | Description | Example | AI Relevance |
|--------|-----------|-------------|---------|--------------|
| `line_id` | `Integer` (PK, auto-increment) | Line item identifier | `301` | — |
| `po_id` | `Integer` (FK → `purchase_order.po_id`) | Parent purchase order | `101` | ⭐ Join to get `order_date` |
| `prod_id` | `Integer` (FK → `products.product_id`) | Product ordered | `42` | ⭐ Product-level demand |
| `unit_price` | `Integer` | Price per unit at time of order | `150` | Historical price tracking |
| `qty_orderd` | `Integer` | Quantity ordered | `100` | ⭐ **Primary demand proxy** — historical order quantities |
| `discount` | `Numeric` | Discount applied | `5.00` | Price adjustment feature |

**Primary Key:** `line_id`  
**Foreign Keys:** `po_id` → `purchase_order`, `prod_id` → `products`

---

### 5.3 `Supplier`

> *Supplier master data. Linked to purchase orders and performance metrics.*

| Column | Data Type | Description | Example | AI Relevance |
|--------|-----------|-------------|---------|--------------|
| `supplier_id` | `BigInt` (PK, auto-increment) | Unique supplier identifier | `7` | Join key |
| `supplier_name` | `VARCHAR(30)`, NOT NULL | Supplier company name | `"MedPharm Dist."` | Supplier label |
| `country` | `VARCHAR(30)` | Country of origin | `"Egypt"` | ⭐ Import lead time proxy |
| `rating` | `Numeric(38,2)` | Supplier quality rating | `4.50` | ⭐ Reliability weighting |
| `currency` | `VARCHAR(30)` | Trading currency | `"EGP"` | FX impact feature |
| `active_status` | `Enum (supplier_active_status_t)` | Active/inactive status | `"ACTIVE"` | Filter dimension |

**Primary Key:** `supplier_id`

---

### 5.4 `Supplier_Product`

> *Which suppliers provide which products, with pricing and lead time constraints.*

| Column | Data Type | Description | Example | AI Relevance |
|--------|-----------|-------------|---------|--------------|
| `sup_prod_id` | `Integer` (PK, auto-increment) | Row identifier | `50` | — |
| `supplier_id` | `Integer` (FK → `Supplier.supplier_id`) | Supplier reference | `7` | Join key |
| `product_id` | `Integer` (FK → `products.product_id`) | Product reference | `42` | Join key |
| `Pack_size` | `Integer` | Units per pack | `30` | Order quantity normalization |
| `MOQ` | `Integer` | Minimum Order Quantity | `10` | ⭐ Ordering constraint for reorder models |
| `Lead_time_days` | `Integer` | Supplier's stated lead time in days | `7` | ⭐ **Critical for safety stock & reorder point** |
| `Price` | `Integer` | Current price per unit | `140` | Cost optimization |
| `Last_update` | `Date` | Last time this record was updated | `2025-09-01` | Data freshness indicator |

---

### 5.5 `replenishment_request`

> *Internal replenishment requests from locations when stock is low — a direct demand signal from the field.*

| Column | Data Type | Description | Example | AI Relevance |
|--------|-----------|-------------|---------|--------------|
| `rep_id` | `BigInt` (PK, auto-increment) | Request identifier | `800` | — |
| `req_loc_id` | `Integer` (FK → `location`) | Location requesting replenishment | `3` | ⭐ Location-level demand signal |
| `product_id` | `Integer` (FK → `products`) | Product requested | `42` | ⭐ Product-level demand signal |
| `requested_qty` | `Integer` | Quantity requested | `50` | ⭐ **Quantity signal** — what the field needs |
| `requested_date` | `Date` | Date the request was made | `2025-11-10` | ⭐ **Time-series key** — urgency patterns |
| `status` | `Enum (generic_status_t)` | Request lifecycle status | `"APPROVED"` | Filter to APPROVED for clean signal |
| `supplier_id` | `Integer` | Preferred supplier (if specified) | `7` | Supplier routing |

**Status Enum:** `DRAFT` | `OPEN` | `APPROVED` | `REJECTED` | `CLOSED` | `CANCELLED`

---

### 5.6 `SupplierPerformace`

> *Aggregated supplier reliability metrics. Key for adjusting safety stock and weighting demand forecasts.*

| Column | Data Type | Description | Example | AI Relevance |
|--------|-----------|-------------|---------|--------------|
| `SupplierId` | `Integer` (PK) | Supplier reference | `7` | Join to `Supplier` |
| `AverageLeadTime` | `Integer` | Average delivery lead time (days) | `5` | ⭐ **Lead time feature** |
| `LeadTimeVariance` | `Integer` | Variability in lead time (days) | `2` | ⭐ **Safety stock adjustment** |
| `FillRate` | `Numeric(5,2)` | % of order quantity actually fulfilled | `95.50` | ⭐ Supply reliability |
| `OTIF` | `Numeric(5,2)` | On-Time In-Full delivery rate (%) | `92.00` | ⭐ Delivery reliability |
| `ShelfLifeCompliance` | `Double` | % of deliveries meeting shelf-life requirements | `98.5` | Quality gate |
| `ReturnRate` | `Numeric(5,2)` | % of delivered goods returned | `1.20` | Effective supply rate |
| `RatingUpdateDate` | `Date` | Date metrics were last computed | `2025-12-01` | Data freshness |

---

## 6. Forecast Output

### 6.1 `Purchase_Forecast`

> *The target output table. The AI model writes its predictions here.*

| Column | Data Type | Description | Example | AI Relevance |
|--------|-----------|-------------|---------|--------------|
| `Forecast_ID` | `Integer` (PK, auto-increment) | Forecast record identifier | `1` | — |
| `Location_ID` | `Integer` (FK) | Target location for the forecast | `3` | Location-level forecast |
| `Product_ID` | `Integer` (FK) | Product being forecast | `42` | Product-level forecast |
| `Expected_Demand` | `Integer` | Predicted demand quantity | `120` | ⭐ **Model output target** |
| `Forecast_date` | `Date` | Date the forecast is for | `2026-03-01` | Forecast horizon |
| `confidence_interval` | `Integer` | Confidence level of the prediction | `85` | Model certainty metric |

---

## 7. Entity Relationship Map

```
┌──────────────────────────────────────────────────────────────────────┐
│                       PRODUCT MASTER DATA                            │
│                                                                      │
│  ┌──────────────┐     M:N      ┌──────────────┐                     │
│  │   products    │◄────────────►│  categories   │                     │
│  │  (product_id) │  (product_   │   (cat_id)    │                     │
│  └──────┬───────┘   category)  └──────────────┘                     │
│         │                                                            │
├─────────┼────────────────────────────────────────────────────────────┤
│         │            INVENTORY & STOCK                               │
│         │                                                            │
│         ├─────────────────┬──────────────────┐                       │
│         ▼                 ▼                  ▼                       │
│  ┌──────────────┐  ┌──────────────┐  ┌──────────────────┐           │
│  │   batches     │  │   location   │  │location_stock_   │           │
│  │  (batch_id)   │  │(location_id) │  │     level        │           │
│  │               │  │              │  │  (product_id +   │           │
│  │  product_id───┤  │  self-ref    │  │   location_id)   │           │
│  │  location_id──┘  │  hierarchy   │  └──────────────────┘           │
│  │  supplier_id     │              │                                 │
│  └──────┬───────┘  └──────┬───────┘                                 │
│         │                 │                                          │
├─────────┼─────────────────┼──────────────────────────────────────────┤
│         │     POINT OF SALE (POS)                                    │
│         │                 │                                          │
│         │                 │                                          │
│         ▼                 ▼                                          │
│  ┌────────────────────────────────┐                                  │
│  │     sale_transaction            │  ◄── ⭐ GROUND-TRUTH DEMAND    │
│  │  (sale_id, location_id,        │                                  │
│  │   transaction_timestamp,       │                                  │
│  │   payment_method, status)      │                                  │
│  └──────────────┬─────────────────┘                                  │
│                 │  1:N                                                │
│                 ▼                                                     │
│  ┌────────────────────────────────┐                                  │
│  │   sale_transaction_item         │                                  │
│  │  (product_id, quantity_sold,   │                                  │
│  │   unit_price, line_total,      │                                  │
│  │   batch_id)                    │                                  │
│  └────────────────────────────────┘                                  │
│                                                                      │
├──────────────────────────────────────────────────────────────────────┤
│                  PROCUREMENT & SUPPLY CHAIN                          │
│                                                                      │
│  ┌──────────────┐      1:N      ┌──────────────┐                    │
│  │   Supplier    │◄─────────────│purchase_order │                    │
│  │(supplier_id)  │              │   (po_id)     │                    │
│  └──────┬───────┘              └──────┬───────┘                    │
│         │                             │                              │
│         │  1:N                        │  1:N                         │
│         ▼                             ▼                              │
│  ┌────────────────┐            ┌──────────────┐                     │
│  │Supplier_Product │            │   PO_items    │                     │
│  │ (supplier_id +  │            │  (po_id +     │                     │
│  │  product_id)    │            │   prod_id)    │                     │
│  │  Lead_time_days │            │  qty_orderd   │                     │
│  │  MOQ, Price     │            └──────────────┘                     │
│  └────────────────┘                                                  │
│                                                                      │
│  ┌────────────────────┐       ┌────────────────────┐                 │
│  │replenishment_      │       │SupplierPerformace   │                 │
│  │    request          │       │ (AverageLeadTime,   │                 │
│  │ (product_id,       │       │  FillRate, OTIF,    │                 │
│  │  req_loc_id,       │       │  LeadTimeVariance)  │                 │
│  │  requested_date,   │       └────────────────────┘                 │
│  │  requested_qty)    │                                               │
│  └────────────────────┘                                               │
│                                                                      │
├──────────────────────────────────────────────────────────────────────┤
│                       FORECAST OUTPUT                                │
│                                                                      │
│  ┌─────────────────────────────────────────────┐                     │
│  │  Purchase_Forecast                           │                     │
│  │  (Product_ID, Location_ID, Forecast_date,   │                     │
│  │   Expected_Demand, confidence_interval)      │                     │
│  └─────────────────────────────────────────────┘                     │
└──────────────────────────────────────────────────────────────────────┘
```

### Key Relationship Summary

| Relationship | Type | Join Condition | Purpose |
|-------------|------|----------------|---------|
| `products` ↔ `categories` | Many-to-Many | via `product_category` | Product classification / seasonality features |
| `batches` → `products` | Many-to-One | `batches.product_id = products.product_id` | Batch ↔ Product linkage |
| `batches` → `location` | Many-to-One | `batches.location_id = location.location_id` | Batch storage location |
| `location_stock_level` → `products` | Many-to-One | `location_stock_level.product_id = products.product_id` | Stock per product |
| `location_stock_level` → `location` | Many-to-One | `location_stock_level.location_id = location.location_id` | Stock per location |
| `sale_transaction` → `location` | Many-to-One | `sale_transaction.location_id = location.location_id` | Sale location |
| `sale_transaction_item` → `sale_transaction` | Many-to-One | `sale_transaction_item.sale_id = sale_transaction.sale_id` | Line items → receipt |
| `sale_transaction_item` → `products` | Many-to-One | `sale_transaction_item.product_id = products.product_id` | Product sold |
| `sale_transaction_item` → `batches` | Many-to-One | `sale_transaction_item.batch_id = batches.batch_id` | Batch traceability |
| `purchase_order` → `Supplier` | Many-to-One | `purchase_order.supplier_id = Supplier.supplier_id` | PO supplier |
| `PO_items` → `purchase_order` | Many-to-One | `PO_items.po_id = purchase_order.po_id` | Line items → order header |
| `PO_items` → `products` | Many-to-One | `PO_items.prod_id = products.product_id` | Product ordered |
| `Supplier_Product` → `Supplier` | Many-to-One | `Supplier_Product.supplier_id = Supplier.supplier_id` | Supplier catalog |
| `Supplier_Product` → `products` | Many-to-One | `Supplier_Product.product_id = products.product_id` | Product catalog per supplier |
| `replenishment_request` → `products` | Many-to-One | `replenishment_request.product_id = products.product_id` | Restock demand signal |
| `replenishment_request` → `location` | Many-to-One | `replenishment_request.req_loc_id = location.location_id` | Requesting location |
| `SupplierPerformace` → `Supplier` | One-to-One | `SupplierPerformace.SupplierId = Supplier.supplier_id` | Performance metrics |


