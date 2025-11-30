CREATE TABLE `Supplier` (
  `supplier_id` serail,
  `supplier_name` varchar(30),
  `supplier_phone` varchar(30),
  `supplier_email` vrachar(30),
  `country` varchar(30),
  `rating` decimal,
  `Currency` vrachar(30),
  `Active_status` ENUM,
  PRIMARY KEY (`supplier_id`),
  KEY `` (`country`, `rating`, `Currency`, `Active_status`)
);

CREATE TABLE `Stocktaking_items` (
  `id` serial,
  `stocktaking_id` int,
  `Product ID` int,
  `count` integer,
  `digital_quantity` integer,
  `expiry_date_observed` date,
  PRIMARY KEY (`id`)
);

CREATE TABLE `products_ingredients` (
  `id` serial,
  `product_id` int,
  `ingredient_id` int,
  `amount` int,
  PRIMARY KEY (`id`)
);

CREATE TABLE `categories` (
  `cat_id` serial,
  `name` varchar(30),
  `description` text,
  `is_active` boolean,
  PRIMARY KEY (`cat_id`)
);

CREATE TABLE `Products` (
  `product_id` Serial,
  `name` varchar(40),
  `barcode` varchar(130),
  `SKU` varchar(64),
  `scientific_name` varchar(40),
  `description` text,
  `cost` integer,
  `selling_price` integer,
  `tax_rate` <type>,
  `concentration` varchar(10),
  `daily_dosage` smallint,
  `quantity_at_hand` integer(),
  `Manufacturer` varchar(30),
  `is_drug` boolean,
  `requires_prescription` boolean,
  `controlled_substance` boolean,
  `Substitutable` boolean,
  `Max allowed units` smallint,
  `Break packs allowed` boolean,
  `drug_type` enum,
  `Category ID` smallint,
  `max_stock_level` int,
  `cycle_stock_expiry_threshold` <type>,
  `safety_stock_expiry_threshold` <type>,
  `anticipatory_stock_expiry_threshold` <type>,
  `reorder_quantity` int,
  `measurement_unit_id` int,
  `controlled_category` varchar(3),
  `storage_conditions` text,
  `created_at` timestamp,
  `updated_at` timestamp,
  `cycle_stock_min` integer,
  `safety_stock_min` Integer,
  PRIMARY KEY (`product_id`),
  KEY `` (`controlled_substance`)
);

CREATE TABLE `ingredients` (
  `id` serial,
  `name` varchar(30),
  `description` text,
  `is_active` boolean,
  PRIMARY KEY (`id`)
);

CREATE TABLE `PurchaseOrder` (
  `po_id` serial,
  `requested_by` int,
  `supplier_id` int,
  `po_number` int,
  `order_date` date,
  `expected_date` date,
  `status` ENUM,
  `total_amount` int,
  PRIMARY KEY (`po_id`),
  KEY `` (`order_date`, `expected_date`)
);

CREATE TABLE `Supplier_Product` (
  `sup_prod_id` serial,
  `supplier_id` int,
  `product_id` int,
  `vendorSKU` varchar(64),
  `Pack_size` int,
  `MOQ` int,
  `Lead_time_days` int,
  `Price` int,
  `Last_update` date,
  PRIMARY KEY (`sup_prod_id`),
  KEY `` (`MOQ`, `Lead_time_days`, `Price`, `Last_update`)
);

CREATE TABLE `location_stock_level` (
  `id` serial,
  `product_id` integer,
  `location_id` smallint,
  `stock_type` varchar(13),
  `on_hand_quantity` integer(4),
  `dispatch_method` varchar(50),
  PRIMARY KEY (`id`)
);

CREATE TABLE `Stocktakings` (
  `stocktaking_id` serial,
  `Date` date,
  `User ID` int,
  `Recorded quantity` integer,
  `Counted quantity` integer,
  `status` varchar(15),
  PRIMARY KEY (`stocktaking_id`)
);

CREATE TABLE `QualityInspection` (
  `inspection_id` serial,
  `GRN_id` int,
  `BatchId` int,
  `Temperature_check` boolean,
  `Packaging_status` ENUM,
  `Expiry_status` ENUM,
  `QCResult` ENUM,
  `Inspector_name` varchar(30),
  `inspectionDate` date,
  PRIMARY KEY (`inspection_id`),
  KEY `` (`Temperature_check`, `Packaging_status`, `Expiry_status`, `QCResult`, `Inspector_name`, `inspectionDate`)
);

CREATE TABLE `batches_shelves` (
  `id` serial,
  `batch_id` int,
  `shelf_id` int,
  `quantity` int,
  `threshold` int,
  PRIMARY KEY (`id`)
);

CREATE TABLE `ReplishmentRequest` (
  `rep_id` serial,
  `req_loc_id` int,
  `supplier_id` int,
  `product_id` int,
  `status` ENUM,
  `requested_Qty` int,
  `requested_date` date,
  PRIMARY KEY (`rep_id`),
  KEY `` (`requested_date`)
);

CREATE TABLE `thresholds` (
  `threshold_id` serial,
  `product_id` integer,
  `location_id` smallint,
  `cycle_stock_min` integer,
  `safety_stock_min` integer,
  `anticipatory_stock_min` integer(4),
  `cycle_stock_max` integer,
  `safety_stock_max` integer,
  `anticipatory_stock_max` integer(6),
  PRIMARY KEY (`threshold_id`)
);

CREATE TABLE `Replishment_routing_rules` (
  `rule_id` serial,
  `location_id` int,
  `primary_warehouse` boolean,
  `Can_access_main` boolean,
  PRIMARY KEY (`rule_id`)
);

CREATE TABLE `measurement_units` (
  `m_id` serial,
  `name` varchar(30),
  `is_base_unit` boolean,
  `con_fact` int,
  `description` text,
  `sympol` varchar(30),
  PRIMARY KEY (`m_id`),
  KEY `` (`is_base_unit`, `con_fact`, `description`, `sympol`)
);

CREATE TABLE `GoodReciept` (
  `GRN_id` serial,
  `PO_id` int,
  `Recieved_Date` date,
  `condition_Status` ENUM,
  PRIMARY KEY (`GRN_id`)
);

CREATE TABLE `GoodRecieptItem` (
  `GRN_item_id` serial,
  `GRN_id` varchar(30),
  `Line_ID` int,
  `BatchId` int,
  `PO_item_ID` int,
  `RecievedQty` int,
  `ExpiryDate` date,
  PRIMARY KEY (`GRN_item_id`),
  KEY `` (`RecievedQty`)
);

CREATE TABLE `Stock_Transfer_Items ` (
  `tranfer_itemId` serial,
  `transfer_Id` int,
  `product_id` int,
  `batch_id` int,
  `Qty` int,
  PRIMARY KEY (`tranfer_itemId`)
);

CREATE TABLE `PO_items` (
  `line_id` serail,
  `po_id` int,
  `prod_id` int,
  `unit_price` int,
  `qty_orderd` int,
  `discount` decimal,
  PRIMARY KEY (`line_id`),
  KEY `` (`discount`)
);

CREATE TABLE `ReturnOrder` (
  `return_id` serial,
  `origin_location_id` int,
  `destination_id` int,
  `reson` varchar(30),
  `created_by` int,
  PRIMARY KEY (`return_id`)
);

CREATE TABLE `SupplierQuotation` (
  `quotation_id ` serial,
  `rfq_id` int,
  `supplier_id` int,
  `delay_time` float,
  PRIMARY KEY (`quotation_id `)
);

CREATE TABLE `RFQ_supp_item` (
  `pfq_item_id` serial,
  `rfq_id` int,
  `supplier_id` int,
  `product_id ` int,
  `unit_price` float,
  `required_lead_time` timestamp,
  PRIMARY KEY (`pfq_item_id`)
);

CREATE TABLE `Users` (
  `user_id` serial,
  `user_name` varchar(),
  `password_hash` varchar(),
  `full_name` varchar(),
  `email` varchar(),
  `phone` varchar(),
  `role_id` int,
  `location_id` int,
  `status` ENUM,
  PRIMARY KEY (`user_id`),
  KEY `` (`status`)
);

CREATE TABLE `RFQ_items` (
  `RFQ_item_id` serial,
  `RFQ_id` int,
  `Product_id` int,
  `Qty` int,
  PRIMARY KEY (`RFQ_item_id`)
);

CREATE TABLE `SupplierPerformace` (
  `SupplierId` serial,
  `AverageLeadTime` int,
  `LeadTimeVariance` int,
  `FillRate` decimal(5,2),
  `OTIF` decimal(5,2),
  `ShelfLifeCompliance` float,
  `ReturnRate` decimal(5,2),
  `RatingUpdateDate` date
);

CREATE TABLE `RFQ_supplier` (
  `RFQ_sipplier_id` serial,
  `RFQ_id` int,
  `Supplier_id` int,
  `status` ENUM,
  PRIMARY KEY (`RFQ_sipplier_id`)
);

CREATE TABLE `Roles` (
  `role_id` serial,
  `role_name` ENUM,
  PRIMARY KEY (`role_id`)
);

CREATE TABLE `SupplierInvoice` (
  `invoice_id` serial,
  `po_id` int,
  `supplier_id` int,
  `invoice_number` varchar(30),
  `invoice_date` date,
  `subtotal_amount` float,
  `tax_amount` float,
  `total_amount` float,
  PRIMARY KEY (`invoice_id`)
);

CREATE TABLE `Location` (
  `location_id` serial,
  `location_name` varchar(),
  `location_type` ENUM,
  `parent_location` int,
  `is_direct_to_main` boolean,
  `address` varchar,
  `status` ENUM,
  PRIMARY KEY (`location_id`)
);

CREATE TABLE `roles_permission_id` (
  `permission_id` int,
  `role_id` int
);

CREATE TABLE `SupplierInvoiceLine` (
  `line_id` serial,
  `invoice_id` int,
  `prod_id` int,
  `qty_invoiced` int,
  `tax_rate` decimal(5,2),
  `unit_price` float,
  `line_total` float,
  PRIMARY KEY (`line_id`)
);

CREATE TABLE `permission` (
  `permission_id` serial,
  `permission_name` varchar(),
  PRIMARY KEY (`permission_id`)
);

CREATE TABLE `Request_for_quotaion` (
  `RFQ_id` serial,
  `user_id` int,
  `created_date` date,
  `status` ENUM,
  PRIMARY KEY (`RFQ_id`)
);

CREATE TABLE `shelves` (
  `shelf_id` serial,
  `location_id` smallint,
  `on_hand_qty` int,
  `dispatch_method` varchar(),
  PRIMARY KEY (`shelf_id`)
);

CREATE TABLE `returnOrderItem` (
  `return_line_id ` serial,
  `return_id ` int,
  `prod_id` int,
  `batch_id` int ,
  `quantity` int,
  `unit_cost` float,
  `total_cost` float,
  PRIMARY KEY (`return_line_id `)
);

CREATE TABLE `Stock_transfers` (
  `transfer_id` serial,
  `fromId` int,
  `Date` date,
  `status` ENUM,
  `toId` int,
  PRIMARY KEY (`transfer_id`)
);

CREATE TABLE `movement_log` (
  `movement_id` serial,
  `Product ID` smallint,
  `Batch id` integer,
  `source_location_id` smallint,
  `destination_location_id` smallint,
  `user_id` smallint,
  `timestamp` timestamp,
  `reference_document_path` varchar,
  `transfer_type` varchar(30),
  PRIMARY KEY (`movement_id`)
);

CREATE TABLE `Batches` (
  `batch_id` serial,
  `product_id` int,
  `location_id` int,
  `stock_type` ENUM,
  `quantity` int,
  `batch_number` varchar(50),
  `cost` int,
  `supplier_id` int,
  `manufacturing_date` date,
  `expiry_date` date,
  `receiving_date` date,
  `alert_date` date,
  `clearance_date` date,
  `parent_batch_id` integer,
  PRIMARY KEY (`batch_id`)
);

CREATE TABLE `Purchase_Forecast` (
  `Forecast_ID` serial,
  `Location_ID` int,
  `Product_ID` int,
  `Expected_Demand` int,
  `Forecast_date` date,
  `confidence_interval` int,
  PRIMARY KEY (`Forecast_ID`),
  KEY `` (`Forecast_date`, `confidence_interval`)
);

