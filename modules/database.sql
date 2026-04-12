SET statement_timeout = 0;
SET lock_timeout = 0;
SET idle_in_transaction_session_timeout = 0;
SET transaction_timeout = 0;
SET client_encoding = 'UTF8';
SET standard_conforming_strings = on;
SELECT pg_catalog.set_config('search_path', '', false);
SET check_function_bodies = false;
SET xmloption = content;
SET client_min_messages = warning;
SET row_security = off;

CREATE TYPE public.generic_status_t AS ENUM (
    'DRAFT',
    'OPEN',
    'APPROVED',
    'REJECTED',
    'CLOSED',
    'CANCELLED'
);
ALTER TYPE public.generic_status_t OWNER TO postgres;

CREATE TYPE public.supplier_active_status_t AS ENUM (
    'active',
    'inactive',
    'ACTIVE',
    'INACTIVE'
);
ALTER TYPE public.supplier_active_status_t OWNER TO postgres;

CREATE TYPE public.supplierstatus AS ENUM (
    'ACTIVE',
    'INACTIVE'
);
ALTER TYPE public.supplierstatus OWNER TO postgres;

CREATE CAST (public.supplierstatus AS character varying) WITH INOUT AS IMPLICIT;
CREATE CAST (character varying AS public.supplierstatus) WITH INOUT AS IMPLICIT;

SET default_tablespace = '';
SET default_table_access_method = heap;

CREATE TABLE public."Batches" (
    batch_id integer NOT NULL,
    product_id integer,
    location_id integer,
    stock_type character varying(30),
    quantity integer,
    batch_number character varying(50),
    cost integer,
    supplier_id integer,
    manufacturing_date date,
    expiry_date date,
    receiving_date date,
    alert_date date,
    clearance_date date,
    parent_batch_id integer
);
ALTER TABLE public."Batches" OWNER TO postgres;

CREATE SEQUENCE public."Batches_batch_id_seq" AS integer START WITH 1 INCREMENT BY 1 NO MINVALUE NO MAXVALUE CACHE 1;
ALTER SEQUENCE public."Batches_batch_id_seq" OWNER TO postgres;
ALTER SEQUENCE public."Batches_batch_id_seq" OWNED BY public."Batches".batch_id;

CREATE TABLE public."GoodReciept" (
    "GRN_id" integer NOT NULL,
    "PO_id" integer,
    "Recieved_Date" date,
    "condition_Status" character varying(30)
);
ALTER TABLE public."GoodReciept" OWNER TO postgres;

CREATE TABLE public."GoodRecieptItem" (
    "GRN_item_id" integer NOT NULL,
    "GRN_id" character varying(30),
    "Line_ID" integer,
    "BatchId" integer,
    "PO_item_ID" integer,
    "RecievedQty" integer,
    "ExpiryDate" date
);
ALTER TABLE public."GoodRecieptItem" OWNER TO postgres;

CREATE SEQUENCE public."GoodRecieptItem_GRN_item_id_seq" AS integer START WITH 1 INCREMENT BY 1 NO MINVALUE NO MAXVALUE CACHE 1;
ALTER SEQUENCE public."GoodRecieptItem_GRN_item_id_seq" OWNER TO postgres;
ALTER SEQUENCE public."GoodRecieptItem_GRN_item_id_seq" OWNED BY public."GoodRecieptItem"."GRN_item_id";

CREATE SEQUENCE public."GoodReciept_GRN_id_seq" AS integer START WITH 1 INCREMENT BY 1 NO MINVALUE NO MAXVALUE CACHE 1;
ALTER SEQUENCE public."GoodReciept_GRN_id_seq" OWNER TO postgres;
ALTER SEQUENCE public."GoodReciept_GRN_id_seq" OWNED BY public."GoodReciept"."GRN_id";

CREATE TABLE public."Location" (
    location_id integer NOT NULL,
    location_name character varying,
    location_type character varying(30),
    parent_location integer,
    is_direct_to_main boolean,
    address character varying,
    status character varying(30)
);
ALTER TABLE public."Location" OWNER TO postgres;

CREATE SEQUENCE public."Location_location_id_seq" AS integer START WITH 1 INCREMENT BY 1 NO MINVALUE NO MAXVALUE CACHE 1;
ALTER SEQUENCE public."Location_location_id_seq" OWNER TO postgres;
ALTER SEQUENCE public."Location_location_id_seq" OWNED BY public."Location".location_id;

CREATE TABLE public."PO_items" (
    line_id integer NOT NULL,
    po_id integer,
    prod_id integer,
    unit_price integer,
    qty_orderd integer,
    discount numeric
);
ALTER TABLE public."PO_items" OWNER TO postgres;

CREATE SEQUENCE public."PO_items_line_id_seq" AS integer START WITH 1 INCREMENT BY 1 NO MINVALUE NO MAXVALUE CACHE 1;
ALTER SEQUENCE public."PO_items_line_id_seq" OWNER TO postgres;
ALTER SEQUENCE public."PO_items_line_id_seq" OWNED BY public."PO_items".line_id;

CREATE TABLE public."Products" (
    product_id integer NOT NULL,
    name character varying(40),
    barcode character varying(130),
    "SKU" character varying(64),
    scientific_name character varying(40),
    description text,
    cost integer,
    selling_price integer,
    concentration character varying(10),
    daily_dosage smallint,
    "Manufacturer" character varying(30),
    is_drug boolean,
    controlled_substance boolean,
    "Substitutable" boolean,
    "Max allowed units" smallint,
    "Break packs allowed" boolean,
    drug_type character varying(30),
    "Category ID" smallint,
    safety_stock_expiry_threshold smallint,
    reorder_quantity integer,
    measurement_unit_id integer,
    controlled_category character varying(3),
    storage_conditions text,
    cycle_stock_min integer,
    safety_stock_min integer
);
ALTER TABLE public."Products" OWNER TO postgres;

CREATE SEQUENCE public."Products_product_id_seq" AS integer START WITH 1 INCREMENT BY 1 NO MINVALUE NO MAXVALUE CACHE 1;
ALTER SEQUENCE public."Products_product_id_seq" OWNER TO postgres;
ALTER SEQUENCE public."Products_product_id_seq" OWNED BY public."Products".product_id;

CREATE TABLE public."PurchaseOrder" (
    po_id integer NOT NULL,
    requested_by integer,
    supplier_id integer,
    po_number integer,
    order_date date,
    expected_date date,
    status character varying(30),
    total_amount integer
);
ALTER TABLE public."PurchaseOrder" OWNER TO postgres;

CREATE SEQUENCE public."PurchaseOrder_po_id_seq" AS integer START WITH 1 INCREMENT BY 1 NO MINVALUE NO MAXVALUE CACHE 1;
ALTER SEQUENCE public."PurchaseOrder_po_id_seq" OWNER TO postgres;
ALTER SEQUENCE public."PurchaseOrder_po_id_seq" OWNED BY public."PurchaseOrder".po_id;

CREATE TABLE public."Purchase_Forecast" (
    "Forecast_ID" integer NOT NULL,
    "Location_ID" integer,
    "Product_ID" integer,
    "Expected_Demand" integer,
    "Forecast_date" date,
    confidence_interval integer
);
ALTER TABLE public."Purchase_Forecast" OWNER TO postgres;

CREATE SEQUENCE public."Purchase_Forecast_Forecast_ID_seq" AS integer START WITH 1 INCREMENT BY 1 NO MINVALUE NO MAXVALUE CACHE 1;
ALTER SEQUENCE public."Purchase_Forecast_Forecast_ID_seq" OWNER TO postgres;
ALTER SEQUENCE public."Purchase_Forecast_Forecast_ID_seq" OWNED BY public."Purchase_Forecast"."Forecast_ID";

CREATE TABLE public."QualityInspection" (
    inspection_id integer NOT NULL,
    "GRN_id" integer,
    "BatchId" integer,
    "Temperature_check" boolean,
    "Packaging_status" character varying(30),
    "Expiry_status" character varying(30),
    "QCResult" character varying(30),
    "Inspector_name" character varying(30),
    "inspectionDate" date
);
ALTER TABLE public."QualityInspection" OWNER TO postgres;

CREATE SEQUENCE public."QualityInspection_inspection_id_seq" AS integer START WITH 1 INCREMENT BY 1 NO MINVALUE NO MAXVALUE CACHE 1;
ALTER SEQUENCE public."QualityInspection_inspection_id_seq" OWNER TO postgres;
ALTER SEQUENCE public."QualityInspection_inspection_id_seq" OWNED BY public."QualityInspection".inspection_id;

CREATE TABLE public."RFQ_items" (
    "RFQ_item_id" integer NOT NULL,
    "RFQ_id" integer,
    "Product_id" integer,
    "Qty" integer
);
ALTER TABLE public."RFQ_items" OWNER TO postgres;

CREATE SEQUENCE public."RFQ_items_RFQ_item_id_seq" AS integer START WITH 1 INCREMENT BY 1 NO MINVALUE NO MAXVALUE CACHE 1;
ALTER SEQUENCE public."RFQ_items_RFQ_item_id_seq" OWNER TO postgres;
ALTER SEQUENCE public."RFQ_items_RFQ_item_id_seq" OWNED BY public."RFQ_items"."RFQ_item_id";

CREATE TABLE public."RFQ_supp_item" (
    pfq_item_id integer NOT NULL,
    rfq_id integer,
    supplier_id integer,
    "product_id " integer,
    unit_price double precision,
    required_lead_time timestamp without time zone
);
ALTER TABLE public."RFQ_supp_item" OWNER TO postgres;

CREATE SEQUENCE public."RFQ_supp_item_pfq_item_id_seq" AS integer START WITH 1 INCREMENT BY 1 NO MINVALUE NO MAXVALUE CACHE 1;
ALTER SEQUENCE public."RFQ_supp_item_pfq_item_id_seq" OWNER TO postgres;
ALTER SEQUENCE public."RFQ_supp_item_pfq_item_id_seq" OWNED BY public."RFQ_supp_item".pfq_item_id;

CREATE TABLE public."RFQ_supplier" (
    "RFQ_sipplier_id" integer NOT NULL,
    "RFQ_id" integer,
    "Supplier_id" integer,
    status character varying(30)
);
ALTER TABLE public."RFQ_supplier" OWNER TO postgres;

CREATE SEQUENCE public."RFQ_supplier_RFQ_sipplier_id_seq" AS integer START WITH 1 INCREMENT BY 1 NO MINVALUE NO MAXVALUE CACHE 1;
ALTER SEQUENCE public."RFQ_supplier_RFQ_sipplier_id_seq" OWNER TO postgres;
ALTER SEQUENCE public."RFQ_supplier_RFQ_sipplier_id_seq" OWNED BY public."RFQ_supplier"."RFQ_sipplier_id";

CREATE TABLE public."ReplishmentRequest" (
    rep_id integer NOT NULL,
    req_loc_id integer,
    supplier_id integer,
    product_id integer,
    status character varying(30),
    "requested_Qty" integer,
    requested_date date
);
ALTER TABLE public."ReplishmentRequest" OWNER TO postgres;

CREATE SEQUENCE public."ReplishmentRequest_rep_id_seq" AS integer START WITH 1 INCREMENT BY 1 NO MINVALUE NO MAXVALUE CACHE 1;
ALTER SEQUENCE public."ReplishmentRequest_rep_id_seq" OWNER TO postgres;
ALTER SEQUENCE public."ReplishmentRequest_rep_id_seq" OWNED BY public."ReplishmentRequest".rep_id;

CREATE TABLE public."Replishment_routing_rules" (
    rule_id integer NOT NULL,
    location_id integer,
    primary_warehouse boolean,
    "Can_access_main" boolean
);
ALTER TABLE public."Replishment_routing_rules" OWNER TO postgres;

CREATE SEQUENCE public."Replishment_routing_rules_rule_id_seq" AS integer START WITH 1 INCREMENT BY 1 NO MINVALUE NO MAXVALUE CACHE 1;
ALTER SEQUENCE public."Replishment_routing_rules_rule_id_seq" OWNER TO postgres;
ALTER SEQUENCE public."Replishment_routing_rules_rule_id_seq" OWNED BY public."Replishment_routing_rules".rule_id;

CREATE TABLE public."Request_for_quotaion" (
    "RFQ_id" integer NOT NULL,
    user_id integer,
    created_date date,
    status character varying(30)
);
ALTER TABLE public."Request_for_quotaion" OWNER TO postgres;

CREATE SEQUENCE public."Request_for_quotaion_RFQ_id_seq" AS integer START WITH 1 INCREMENT BY 1 NO MINVALUE NO MAXVALUE CACHE 1;
ALTER SEQUENCE public."Request_for_quotaion_RFQ_id_seq" OWNER TO postgres;
ALTER SEQUENCE public."Request_for_quotaion_RFQ_id_seq" OWNED BY public."Request_for_quotaion"."RFQ_id";

CREATE TABLE public."ReturnOrder" (
    return_id integer NOT NULL,
    origin_location_id integer,
    destination_id integer,
    reson character varying(30),
    created_by integer
);
ALTER TABLE public."ReturnOrder" OWNER TO postgres;

CREATE SEQUENCE public."ReturnOrder_return_id_seq" AS integer START WITH 1 INCREMENT BY 1 NO MINVALUE NO MAXVALUE CACHE 1;
ALTER SEQUENCE public."ReturnOrder_return_id_seq" OWNER TO postgres;
ALTER SEQUENCE public."ReturnOrder_return_id_seq" OWNED BY public."ReturnOrder".return_id;

CREATE TABLE public."Roles" (
    role_id integer NOT NULL,
    role_name character varying(30)
);
ALTER TABLE public."Roles" OWNER TO postgres;

CREATE SEQUENCE public."Roles_role_id_seq" AS integer START WITH 1 INCREMENT BY 1 NO MINVALUE NO MAXVALUE CACHE 1;
ALTER SEQUENCE public."Roles_role_id_seq" OWNER TO postgres;
ALTER SEQUENCE public."Roles_role_id_seq" OWNED BY public."Roles".role_id;

CREATE TABLE public."Stock_Transfer_Items " (
    "tranfer_itemId" integer NOT NULL,
    "transfer_Id" integer,
    product_id integer,
    batch_id integer,
    "Qty" integer
);
ALTER TABLE public."Stock_Transfer_Items " OWNER TO postgres;

CREATE SEQUENCE public."Stock_Transfer_Items _tranfer_itemId_seq" AS integer START WITH 1 INCREMENT BY 1 NO MINVALUE NO MAXVALUE CACHE 1;
ALTER SEQUENCE public."Stock_Transfer_Items _tranfer_itemId_seq" OWNER TO postgres;
ALTER SEQUENCE public."Stock_Transfer_Items _tranfer_itemId_seq" OWNED BY public."Stock_Transfer_Items "."tranfer_itemId";

CREATE TABLE public."Stock_transfers" (
    transfer_id integer NOT NULL,
    "fromId" integer,
    "Date" date,
    status character varying(30),
    "toId" integer
);
ALTER TABLE public."Stock_transfers" OWNER TO postgres;

CREATE SEQUENCE public."Stock_transfers_transfer_id_seq" AS integer START WITH 1 INCREMENT BY 1 NO MINVALUE NO MAXVALUE CACHE 1;
ALTER SEQUENCE public."Stock_transfers_transfer_id_seq" OWNER TO postgres;
ALTER SEQUENCE public."Stock_transfers_transfer_id_seq" OWNED BY public."Stock_transfers".transfer_id;

CREATE TABLE public."Stocktaking_items" (
    id integer NOT NULL,
    stocktaking_id integer,
    "Product ID" integer,
    count integer,
    digital_quantity integer,
    expiry_date_observed date
);
ALTER TABLE public."Stocktaking_items" OWNER TO postgres;

CREATE SEQUENCE public."Stocktaking_items_id_seq" AS integer START WITH 1 INCREMENT BY 1 NO MINVALUE NO MAXVALUE CACHE 1;
ALTER SEQUENCE public."Stocktaking_items_id_seq" OWNER TO postgres;
ALTER SEQUENCE public."Stocktaking_items_id_seq" OWNED BY public."Stocktaking_items".id;

CREATE TABLE public."Stocktakings" (
    stocktaking_id integer NOT NULL,
    "Date" date,
    "User ID" integer,
    status character varying(15)
);
ALTER TABLE public."Stocktakings" OWNER TO postgres;

CREATE SEQUENCE public."Stocktakings_stocktaking_id_seq" AS integer START WITH 1 INCREMENT BY 1 NO MINVALUE NO MAXVALUE CACHE 1;
ALTER SEQUENCE public."Stocktakings_stocktaking_id_seq" OWNER TO postgres;
ALTER SEQUENCE public."Stocktakings_stocktaking_id_seq" OWNED BY public."Stocktakings".stocktaking_id;

CREATE TABLE public."Supplier" (
    supplier_id integer NOT NULL,
    supplier_name character varying(30),
    supplier_phone character varying(30),
    supplier_email character varying(30),
    country character varying(30),
    rating numeric,
    "Currency" character varying(30),
    "Active_status" character varying(30)
);
ALTER TABLE public."Supplier" OWNER TO postgres;

CREATE TABLE public."SupplierInvoice" (
    invoice_id integer NOT NULL,
    po_id integer,
    supplier_id integer,
    invoice_number character varying(30),
    invoice_date date,
    subtotal_amount double precision,
    tax_amount double precision,
    total_amount double precision
);
ALTER TABLE public."SupplierInvoice" OWNER TO postgres;

CREATE TABLE public."SupplierInvoiceLine" (
    line_id integer NOT NULL,
    invoice_id integer,
    prod_id integer,
    qty_invoiced integer,
    tax_rate numeric(5,2),
    unit_price double precision,
    line_total double precision
);
ALTER TABLE public."SupplierInvoiceLine" OWNER TO postgres;

CREATE SEQUENCE public."SupplierInvoiceLine_line_id_seq" AS integer START WITH 1 INCREMENT BY 1 NO MINVALUE NO MAXVALUE CACHE 1;
ALTER SEQUENCE public."SupplierInvoiceLine_line_id_seq" OWNER TO postgres;
ALTER SEQUENCE public."SupplierInvoiceLine_line_id_seq" OWNED BY public."SupplierInvoiceLine".line_id;

CREATE SEQUENCE public."SupplierInvoice_invoice_id_seq" AS integer START WITH 1 INCREMENT BY 1 NO MINVALUE NO MAXVALUE CACHE 1;
ALTER SEQUENCE public."SupplierInvoice_invoice_id_seq" OWNER TO postgres;
ALTER SEQUENCE public."SupplierInvoice_invoice_id_seq" OWNED BY public."SupplierInvoice".invoice_id;

CREATE TABLE public."SupplierPerformace" (
    "SupplierId" integer NOT NULL,
    "AverageLeadTime" integer,
    "LeadTimeVariance" integer,
    "FillRate" numeric(5,2),
    "OTIF" numeric(5,2),
    "ShelfLifeCompliance" double precision,
    "ReturnRate" numeric(5,2),
    "RatingUpdateDate" date
);
ALTER TABLE public."SupplierPerformace" OWNER TO postgres;

CREATE SEQUENCE public."SupplierPerformace_SupplierId_seq" AS integer START WITH 1 INCREMENT BY 1 NO MINVALUE NO MAXVALUE CACHE 1;
ALTER SEQUENCE public."SupplierPerformace_SupplierId_seq" OWNER TO postgres;
ALTER SEQUENCE public."SupplierPerformace_SupplierId_seq" OWNED BY public."SupplierPerformace"."SupplierId";

CREATE TABLE public."SupplierQuotation" (
    "quotation_id " integer NOT NULL,
    rfq_id integer,
    supplier_id integer,
    delay_time double precision
);
ALTER TABLE public."SupplierQuotation" OWNER TO postgres;

CREATE SEQUENCE public."SupplierQuotation_quotation_id _seq" AS integer START WITH 1 INCREMENT BY 1 NO MINVALUE NO MAXVALUE CACHE 1;
ALTER SEQUENCE public."SupplierQuotation_quotation_id _seq" OWNER TO postgres;
ALTER SEQUENCE public."SupplierQuotation_quotation_id _seq" OWNED BY public."SupplierQuotation"."quotation_id ";

CREATE TABLE public."Supplier_Product" (
    sup_prod_id integer NOT NULL,
    supplier_id integer,
    product_id integer,
    "vendorSKU" character varying(64),
    "Pack_size" integer,
    "MOQ" integer,
    "Lead_time_days" integer,
    "Price" integer,
    "Last_update" date
);
ALTER TABLE public."Supplier_Product" OWNER TO postgres;

CREATE SEQUENCE public."Supplier_Product_sup_prod_id_seq" AS integer START WITH 1 INCREMENT BY 1 NO MINVALUE NO MAXVALUE CACHE 1;
ALTER SEQUENCE public."Supplier_Product_sup_prod_id_seq" OWNER TO postgres;
ALTER SEQUENCE public."Supplier_Product_sup_prod_id_seq" OWNED BY public."Supplier_Product".sup_prod_id;
ALTER SEQUENCE public."Supplier_Product_sup_prod_id_seq" OWNED BY public."Supplier_Product".sup_prod_id;

CREATE SEQUENCE public."Supplier_supplier_id_seq" AS integer START WITH 1 INCREMENT BY 1 NO MINVALUE NO MAXVALUE CACHE 1;
ALTER SEQUENCE public."Supplier_supplier_id_seq" OWNER TO postgres;
ALTER SEQUENCE public."Supplier_supplier_id_seq" OWNED BY public."Supplier".supplier_id;

CREATE TABLE public."Users" (
    user_id integer NOT NULL,
    user_name character varying,
    password_hash character varying,
    full_name character varying,
    email character varying,
    phone character varying,
    role_id integer,
    location_id integer,
    status character varying(30)
);
ALTER TABLE public."Users" OWNER TO postgres;

CREATE SEQUENCE public."Users_user_id_seq" AS integer START WITH 1 INCREMENT BY 1 NO MINVALUE NO MAXVALUE CACHE 1;
ALTER SEQUENCE public."Users_user_id_seq" OWNER TO postgres;
ALTER SEQUENCE public."Users_user_id_seq" OWNED BY public."Users".user_id;

CREATE TABLE public.batches (
    batch_id integer NOT NULL,
    alert_date date,
    batch_number character varying(50),
    clearance_date date,
    cost integer,
    expiry_date date,
    manufacturing_date date,
    quantity integer,
    receiving_date date,
    stock_type character varying(255),
    supplier_id integer,
    location_id integer NOT NULL,
    parent_batch_id integer,
    product_id integer NOT NULL,
    CONSTRAINT batches_stock_type_check CHECK (((stock_type)::text = ANY ((ARRAY['AVAILABLE'::character varying, 'SELLABLE'::character varying, 'DAMAGED'::character varying, 'EXPIRED'::character varying, 'QUARANTINE'::character varying])::text[])))
);
ALTER TABLE public.batches OWNER TO postgres;

CREATE SEQUENCE public.batches_batch_id_seq AS integer START WITH 1 INCREMENT BY 1 NO MINVALUE NO MAXVALUE CACHE 1;
ALTER SEQUENCE public.batches_batch_id_seq OWNER TO postgres;
ALTER SEQUENCE public.batches_batch_id_seq OWNED BY public.batches.batch_id;

CREATE TABLE public.batches_shelves (
    id integer NOT NULL,
    batch_id integer,
    shelf_id integer,
    quantity integer,
    threshold integer
);
ALTER TABLE public.batches_shelves OWNER TO postgres;

CREATE SEQUENCE public.batches_shelves_id_seq AS integer START WITH 1 INCREMENT BY 1 NO MINVALUE NO MAXVALUE CACHE 1;
ALTER SEQUENCE public.batches_shelves_id_seq OWNER TO postgres;
ALTER SEQUENCE public.batches_shelves_id_seq OWNED BY public.batches_shelves.id;

CREATE TABLE public.atc_codes (
    atc_id integer NOT NULL,
    code character varying(20) NOT NULL UNIQUE,
    name character varying(255) NOT NULL,
    description text
);
ALTER TABLE public.atc_codes OWNER TO postgres;

CREATE SEQUENCE public.atc_codes_atc_id_seq AS integer START WITH 1 INCREMENT BY 1 NO MINVALUE NO MAXVALUE CACHE 1;
ALTER SEQUENCE public.atc_codes_atc_id_seq OWNER TO postgres;
ALTER SEQUENCE public.atc_codes_atc_id_seq OWNED BY public.atc_codes.atc_id;

CREATE TABLE public.categories (
    cat_id integer NOT NULL,
    name character varying(30),
    description text
);
ALTER TABLE public.categories OWNER TO postgres;

CREATE SEQUENCE public.categories_cat_id_seq AS integer START WITH 1 INCREMENT BY 1 NO MINVALUE NO MAXVALUE CACHE 1;
ALTER SEQUENCE public.categories_cat_id_seq OWNER TO postgres;
ALTER SEQUENCE public.categories_cat_id_seq OWNED BY public.categories.cat_id;

CREATE TABLE public.ingredients (
    id integer NOT NULL,
    name character varying(30),
    description text,
    is_active boolean
);
ALTER TABLE public.ingredients OWNER TO postgres;

CREATE SEQUENCE public.ingredients_id_seq AS integer START WITH 1 INCREMENT BY 1 NO MINVALUE NO MAXVALUE CACHE 1;
ALTER SEQUENCE public.ingredients_id_seq OWNER TO postgres;
ALTER SEQUENCE public.ingredients_id_seq OWNED BY public.ingredients.id;

CREATE TABLE public.location (
    location_id integer NOT NULL,
    address character varying(255),
    is_direct_to_main boolean,
    location_name character varying(50) NOT NULL,
    location_type character varying(20) NOT NULL,
    status character varying(20),
    parent_location_id integer,
    parent_location integer,
    CONSTRAINT location_location_type_check CHECK (((location_type)::text = ANY ((ARRAY['WAREHOUSE'::character varying, 'STORE'::character varying, 'PHARMACY'::character varying, 'BRANCH'::character varying, 'ZONE'::character varying, 'SECTION'::character varying])::text[]))),
    CONSTRAINT location_status_check CHECK (((status)::text = ANY ((ARRAY['ACTIVE'::character varying, 'INACTIVE'::character varying, 'MAINTENANCE'::character varying, 'CLOSED'::character varying])::text[])))
);
ALTER TABLE public.location OWNER TO postgres;

CREATE SEQUENCE public.location_location_id_seq AS integer START WITH 1 INCREMENT BY 1 NO MINVALUE NO MAXVALUE CACHE 1;
ALTER SEQUENCE public.location_location_id_seq OWNER TO postgres;
ALTER SEQUENCE public.location_location_id_seq OWNED BY public.location.location_id;

CREATE TABLE public.location_stock_level (
    id integer NOT NULL,
    product_id integer,
    location_id integer,
    stock_type character varying(13),
    on_hand_quantity integer,
    dispatch_method character varying(50)
);
ALTER TABLE public.location_stock_level OWNER TO postgres;

CREATE SEQUENCE public.location_stock_level_id_seq AS integer START WITH 1 INCREMENT BY 1 NO MINVALUE NO MAXVALUE CACHE 1;
ALTER SEQUENCE public.location_stock_level_id_seq OWNER TO postgres;
ALTER SEQUENCE public.location_stock_level_id_seq OWNED BY public.location_stock_level.id;

CREATE TABLE public.measurement_units (
    m_id integer NOT NULL,
    name character varying(30),
    is_base_unit boolean,
    con_fact integer,
    description text,
    sympol character varying(30)
);
ALTER TABLE public.measurement_units OWNER TO postgres;

CREATE SEQUENCE public.measurement_units_m_id_seq AS integer START WITH 1 INCREMENT BY 1 NO MINVALUE NO MAXVALUE CACHE 1;
ALTER SEQUENCE public.measurement_units_m_id_seq OWNER TO postgres;
ALTER SEQUENCE public.measurement_units_m_id_seq OWNED BY public.measurement_units.m_id;

CREATE TABLE public.movement_log (
    movement_id integer NOT NULL,
    "Batch id" integer,
    source_location_id smallint,
    destination_location_id smallint,
    user_id smallint,
    "timestamp" timestamp without time zone,
    reference_document_path character varying,
    transfer_type character varying(30)
);
ALTER TABLE public.movement_log OWNER TO postgres;

CREATE SEQUENCE public.movement_log_movement_id_seq AS integer START WITH 1 INCREMENT BY 1 NO MINVALUE NO MAXVALUE CACHE 1;
ALTER SEQUENCE public.movement_log_movement_id_seq OWNER TO postgres;
ALTER SEQUENCE public.movement_log_movement_id_seq OWNED BY public.movement_log.movement_id;

CREATE TABLE public.permission (
    permission_id integer NOT NULL,
    permission_name character varying
);
ALTER TABLE public.permission OWNER TO postgres;

CREATE SEQUENCE public.permission_permission_id_seq AS integer START WITH 1 INCREMENT BY 1 NO MINVALUE NO MAXVALUE CACHE 1;
ALTER SEQUENCE public.permission_permission_id_seq OWNER TO postgres;
ALTER SEQUENCE public.permission_permission_id_seq OWNED BY public.permission.permission_id;

CREATE TABLE public.product_category (
    product_id integer NOT NULL,
    category_id integer NOT NULL
);
ALTER TABLE public.product_category OWNER TO postgres;

CREATE TABLE public.products (
    product_id integer NOT NULL,
    barcode character varying(130),
    controlled_substance boolean,
    cost integer,
    description character varying(255),
    is_drug boolean,
    name character varying(40) NOT NULL,
    scientific_name character varying(40),
    selling_price integer,
    sku character varying(64),
    measurement_unit_id integer,
    manufacturer character varying(100),
    strength character varying(50),
    atc_id integer
);
ALTER TABLE public.products OWNER TO postgres;

CREATE TABLE public.products_categories (
    cat_id integer NOT NULL,
    product_id integer NOT NULL
);
ALTER TABLE public.products_categories OWNER TO postgres;

CREATE TABLE public.products_ingredients (
    id integer NOT NULL,
    product_id integer,
    ingredient_id integer,
    amount integer
);
ALTER TABLE public.products_ingredients OWNER TO postgres;

CREATE SEQUENCE public.products_ingredients_id_seq AS integer START WITH 1 INCREMENT BY 1 NO MINVALUE NO MAXVALUE CACHE 1;
ALTER SEQUENCE public.products_ingredients_id_seq OWNER TO postgres;
ALTER SEQUENCE public.products_ingredients_id_seq OWNED BY public.products_ingredients.id;

CREATE SEQUENCE public.products_product_id_seq AS integer START WITH 1 INCREMENT BY 1 NO MINVALUE NO MAXVALUE CACHE 1;
ALTER SEQUENCE public.products_product_id_seq OWNER TO postgres;
ALTER SEQUENCE public.products_product_id_seq OWNED BY public.products.product_id;

CREATE TABLE public.purchase_order (
    po_id bigint NOT NULL,
    expected_date date,
    order_date date,
    po_number integer,
    requested_by integer,
    status character varying(255),
    supplier_id integer,
    total_amount integer,
    CONSTRAINT purchase_order_status_check CHECK (((status)::text = ANY ((ARRAY['PENDING'::character varying, 'APPROVED'::character varying, 'CONVERTED'::character varying, 'CANCELLED'::character varying, 'COMPLETED'::character varying])::text[])))
);
ALTER TABLE public.purchase_order OWNER TO postgres;

CREATE SEQUENCE public.purchase_order_po_id_seq START WITH 1 INCREMENT BY 1 NO MINVALUE NO MAXVALUE CACHE 1;
ALTER SEQUENCE public.purchase_order_po_id_seq OWNER TO postgres;
ALTER SEQUENCE public.purchase_order_po_id_seq OWNED BY public.purchase_order.po_id;

CREATE TABLE public.replenishment_request (
    rep_id bigint NOT NULL,
    req_loc_id integer,
    product_id integer,
    requested_date date,
    requested_qty integer,
    status public.generic_status_t,
    supplier_id integer,
    CONSTRAINT replenishment_request_status_check CHECK ((status = ANY (ARRAY['DRAFT'::public.generic_status_t, 'OPEN'::public.generic_status_t, 'APPROVED'::public.generic_status_t, 'REJECTED'::public.generic_status_t, 'CLOSED'::public.generic_status_t, 'CANCELLED'::public.generic_status_t])))
);
ALTER TABLE public.replenishment_request OWNER TO postgres;

CREATE SEQUENCE public.replenishment_request_rep_id_seq START WITH 1 INCREMENT BY 1 NO MINVALUE NO MAXVALUE CACHE 1;
ALTER SEQUENCE public.replenishment_request_rep_id_seq OWNER TO postgres;
ALTER SEQUENCE public.replenishment_request_rep_id_seq OWNED BY public.replenishment_request.rep_id;

CREATE TABLE public.request_for_quotation (
    rfq_id bigint NOT NULL,
    created_date date,
    status character varying(255),
    user_id bigint,
    CONSTRAINT request_for_quotation_status_check CHECK (((status)::text = ANY ((ARRAY['DRAFT'::character varying, 'PENDING_APPROVAL'::character varying, 'CONVERTED'::character varying])::text[])))
);
ALTER TABLE public.request_for_quotation OWNER TO postgres;

CREATE SEQUENCE public.request_for_quotation_rfq_id_seq START WITH 1 INCREMENT BY 1 NO MINVALUE NO MAXVALUE CACHE 1;
ALTER SEQUENCE public.request_for_quotation_rfq_id_seq OWNER TO postgres;
ALTER SEQUENCE public.request_for_quotation_rfq_id_seq OWNED BY public.request_for_quotation.rfq_id;

CREATE TABLE public."returnOrderItem" (
    "return_line_id " integer NOT NULL,
    "return_id " integer,
    prod_id integer,
    batch_id integer,
    quantity integer,
    unit_cost double precision,
    total_cost double precision
);
ALTER TABLE public."returnOrderItem" OWNER TO postgres;

CREATE SEQUENCE public."returnOrderItem_return_line_id _seq" AS integer START WITH 1 INCREMENT BY 1 NO MINVALUE NO MAXVALUE CACHE 1;
ALTER SEQUENCE public."returnOrderItem_return_line_id _seq" OWNER TO postgres;
ALTER SEQUENCE public."returnOrderItem_return_line_id _seq" OWNED BY public."returnOrderItem"."return_line_id ";

CREATE TABLE public.rfq_items (
    rfq_item_id bigint NOT NULL,
    product_id integer,
    qty integer,
    rfq_id bigint
);
ALTER TABLE public.rfq_items OWNER TO postgres;

CREATE SEQUENCE public.rfq_items_rfq_item_id_seq START WITH 1 INCREMENT BY 1 NO MINVALUE NO MAXVALUE CACHE 1;
ALTER SEQUENCE public.rfq_items_rfq_item_id_seq OWNER TO postgres;
ALTER SEQUENCE public.rfq_items_rfq_item_id_seq OWNED BY public.rfq_items.rfq_item_id;

CREATE TABLE public.roles (
    role_id integer NOT NULL,
    role_name character varying(255) NOT NULL
);
ALTER TABLE public.roles OWNER TO postgres;

CREATE TABLE public.roles_permission_id (
    permission_id integer,
    role_id integer
);
ALTER TABLE public.roles_permission_id OWNER TO postgres;

CREATE SEQUENCE public.roles_role_id_seq AS integer START WITH 1 INCREMENT BY 1 NO MINVALUE NO MAXVALUE CACHE 1;
ALTER SEQUENCE public.roles_role_id_seq OWNER TO postgres;
ALTER SEQUENCE public.roles_role_id_seq OWNED BY public.roles.role_id;

CREATE TABLE public.shelves (
    shelf_id integer NOT NULL,
    location_id integer,
    on_hand_qty integer,
    dispatch_method character varying
);
ALTER TABLE public.shelves OWNER TO postgres;

CREATE SEQUENCE public.shelves_shelf_id_seq AS integer START WITH 1 INCREMENT BY 1 NO MINVALUE NO MAXVALUE CACHE 1;
ALTER SEQUENCE public.shelves_shelf_id_seq OWNER TO postgres;
ALTER SEQUENCE public.shelves_shelf_id_seq OWNED BY public.shelves.shelf_id;

CREATE TABLE public.supplier (
    supplier_id bigint NOT NULL,
    active_status public.supplier_active_status_t,
    country character varying(30),
    currency character varying(30),
    rating numeric(38,2),
    supplier_email character varying(30),
    supplier_name character varying(30) NOT NULL,
    supplier_phone character varying(30)
);
ALTER TABLE public.supplier OWNER TO postgres;

CREATE SEQUENCE public.supplier_supplier_id_seq START WITH 1 INCREMENT BY 1 NO MINVALUE NO MAXVALUE CACHE 1;
ALTER SEQUENCE public.supplier_supplier_id_seq OWNER TO postgres;
ALTER SEQUENCE public.supplier_supplier_id_seq OWNED BY public.supplier.supplier_id;

CREATE TABLE public.users (
    user_id bigint NOT NULL,
    created_at timestamp(6) without time zone,
    email character varying(255),
    full_name character varying(200),
    location_id integer,
    password_hash character varying(255) NOT NULL,
    phone character varying(30),
    role_id integer,
    status character varying(255) NOT NULL,
    user_name character varying(100) NOT NULL,
    CONSTRAINT users_status_check CHECK (((status)::text = ANY ((ARRAY['ACTIVE'::character varying, 'INACTIVE'::character varying, 'SUSPENDED'::character varying])::text[])))
);
ALTER TABLE public.users OWNER TO postgres;

CREATE SEQUENCE public.users_user_id_seq START WITH 1 INCREMENT BY 1 NO MINVALUE NO MAXVALUE CACHE 1;
ALTER SEQUENCE public.users_user_id_seq OWNER TO postgres;
ALTER SEQUENCE public.users_user_id_seq OWNED BY public.users.user_id;

ALTER TABLE ONLY public."Batches" ALTER COLUMN batch_id SET DEFAULT nextval('public."Batches_batch_id_seq"'::regclass);
ALTER TABLE ONLY public."GoodReciept" ALTER COLUMN "GRN_id" SET DEFAULT nextval('public."GoodReciept_GRN_id_seq"'::regclass);
ALTER TABLE ONLY public."GoodRecieptItem" ALTER COLUMN "GRN_item_id" SET DEFAULT nextval('public."GoodRecieptItem_GRN_item_id_seq"'::regclass);
ALTER TABLE ONLY public."Location" ALTER COLUMN location_id SET DEFAULT nextval('public."Location_location_id_seq"'::regclass);
ALTER TABLE ONLY public."PO_items" ALTER COLUMN line_id SET DEFAULT nextval('public."PO_items_line_id_seq"'::regclass);
ALTER TABLE ONLY public."Products" ALTER COLUMN product_id SET DEFAULT nextval('public."Products_product_id_seq"'::regclass);
ALTER TABLE ONLY public."PurchaseOrder" ALTER COLUMN po_id SET DEFAULT nextval('public."PurchaseOrder_po_id_seq"'::regclass);
ALTER TABLE ONLY public."Purchase_Forecast" ALTER COLUMN "Forecast_ID" SET DEFAULT nextval('public."Purchase_Forecast_Forecast_ID_seq"'::regclass);
ALTER TABLE ONLY public."QualityInspection" ALTER COLUMN inspection_id SET DEFAULT nextval('public."QualityInspection_inspection_id_seq"'::regclass);
ALTER TABLE ONLY public."RFQ_items" ALTER COLUMN "RFQ_item_id" SET DEFAULT nextval('public."RFQ_items_RFQ_item_id_seq"'::regclass);
ALTER TABLE ONLY public."RFQ_supp_item" ALTER COLUMN pfq_item_id SET DEFAULT nextval('public."RFQ_supp_item_pfq_item_id_seq"'::regclass);
ALTER TABLE ONLY public."RFQ_supplier" ALTER COLUMN "RFQ_sipplier_id" SET DEFAULT nextval('public."RFQ_supplier_RFQ_sipplier_id_seq"'::regclass);
ALTER TABLE ONLY public."ReplishmentRequest" ALTER COLUMN rep_id SET DEFAULT nextval('public."ReplishmentRequest_rep_id_seq"'::regclass);
ALTER TABLE ONLY public."Replishment_routing_rules" ALTER COLUMN rule_id SET DEFAULT nextval('public."Replishment_routing_rules_rule_id_seq"'::regclass);
ALTER TABLE ONLY public."Request_for_quotaion" ALTER COLUMN "RFQ_id" SET DEFAULT nextval('public."Request_for_quotaion_RFQ_id_seq"'::regclass);
ALTER TABLE ONLY public."ReturnOrder" ALTER COLUMN return_id SET DEFAULT nextval('public."ReturnOrder_return_id_seq"'::regclass);
ALTER TABLE ONLY public."Roles" ALTER COLUMN role_id SET DEFAULT nextval('public."Roles_role_id_seq"'::regclass);
ALTER TABLE ONLY public."Stock_Transfer_Items " ALTER COLUMN "tranfer_itemId" SET DEFAULT nextval('public."Stock_Transfer_Items _tranfer_itemId_seq"'::regclass);
ALTER TABLE ONLY public."Stock_transfers" ALTER COLUMN transfer_id SET DEFAULT nextval('public."Stock_transfers_transfer_id_seq"'::regclass);
ALTER TABLE ONLY public."Stocktaking_items" ALTER COLUMN id SET DEFAULT nextval('public."Stocktaking_items_id_seq"'::regclass);
ALTER TABLE ONLY public."Stocktakings" ALTER COLUMN stocktaking_id SET DEFAULT nextval('public."Stocktakings_stocktaking_id_seq"'::regclass);
ALTER TABLE ONLY public."Supplier" ALTER COLUMN supplier_id SET DEFAULT nextval('public."Supplier_supplier_id_seq"'::regclass);
ALTER TABLE ONLY public."SupplierInvoice" ALTER COLUMN invoice_id SET DEFAULT nextval('public."SupplierInvoice_invoice_id_seq"'::regclass);
ALTER TABLE ONLY public."SupplierInvoiceLine" ALTER COLUMN line_id SET DEFAULT nextval('public."SupplierInvoiceLine_line_id_seq"'::regclass);
ALTER TABLE ONLY public."SupplierPerformace" ALTER COLUMN "SupplierId" SET DEFAULT nextval('public."SupplierPerformace_SupplierId_seq"'::regclass);
ALTER TABLE ONLY public."SupplierQuotation" ALTER COLUMN "quotation_id " SET DEFAULT nextval('public."SupplierQuotation_quotation_id _seq"'::regclass);
ALTER TABLE ONLY public.atc_codes ALTER COLUMN atc_id SET DEFAULT nextval('public.atc_codes_atc_id_seq'::regclass);
ALTER TABLE ONLY public."Supplier_Product" ALTER COLUMN sup_prod_id SET DEFAULT nextval('public."Supplier_Product_sup_prod_id_seq"'::regclass);
ALTER TABLE ONLY public."Users" ALTER COLUMN user_id SET DEFAULT nextval('public."Users_user_id_seq"'::regclass);

ALTER TABLE ONLY public.batches ALTER COLUMN batch_id SET DEFAULT nextval('public.batches_batch_id_seq'::regclass);
ALTER TABLE ONLY public.batches_shelves ALTER COLUMN id SET DEFAULT nextval('public.batches_shelves_id_seq'::regclass);
ALTER TABLE ONLY public.categories ALTER COLUMN cat_id SET DEFAULT nextval('public.categories_cat_id_seq'::regclass);
ALTER TABLE ONLY public.ingredients ALTER COLUMN id SET DEFAULT nextval('public.ingredients_id_seq'::regclass);
ALTER TABLE ONLY public.location ALTER COLUMN location_id SET DEFAULT nextval('public.location_location_id_seq'::regclass);
ALTER TABLE ONLY public.location_stock_level ALTER COLUMN id SET DEFAULT nextval('public.location_stock_level_id_seq'::regclass);
ALTER TABLE ONLY public.measurement_units ALTER COLUMN m_id SET DEFAULT nextval('public.measurement_units_m_id_seq'::regclass);
ALTER TABLE ONLY public.movement_log ALTER COLUMN movement_id SET DEFAULT nextval('public.movement_log_movement_id_seq'::regclass);
ALTER TABLE ONLY public.permission ALTER COLUMN permission_id SET DEFAULT nextval('public.permission_permission_id_seq'::regclass);
ALTER TABLE ONLY public.products ALTER COLUMN product_id SET DEFAULT nextval('public.products_product_id_seq'::regclass);
ALTER TABLE ONLY public.products_ingredients ALTER COLUMN id SET DEFAULT nextval('public.products_ingredients_id_seq'::regclass);
ALTER TABLE ONLY public.purchase_order ALTER COLUMN po_id SET DEFAULT nextval('public.purchase_order_po_id_seq'::regclass);
ALTER TABLE ONLY public.replenishment_request ALTER COLUMN rep_id SET DEFAULT nextval('public.replenishment_request_rep_id_seq'::regclass);
-- Fixed sequence reference here (removed stray quote in original)
ALTER TABLE ONLY public.request_for_quotation ALTER COLUMN rfq_id SET DEFAULT nextval('public.request_for_quotation_rfq_id_seq'::regclass);
ALTER TABLE ONLY public."returnOrderItem" ALTER COLUMN "return_line_id " SET DEFAULT nextval('public."returnOrderItem_return_line_id _seq"'::regclass);
ALTER TABLE ONLY public.rfq_items ALTER COLUMN rfq_item_id SET DEFAULT nextval('public.rfq_items_rfq_item_id_seq'::regclass);
ALTER TABLE ONLY public.rfq_items ALTER COLUMN rfq_item_id SET DEFAULT nextval('public.rfq_items_rfq_item_id_seq'::regclass);
ALTER TABLE ONLY public.roles ALTER COLUMN role_id SET DEFAULT nextval('public.roles_role_id_seq'::regclass);
ALTER TABLE ONLY public.shelves ALTER COLUMN shelf_id SET DEFAULT nextval('public.shelves_shelf_id_seq'::regclass);
ALTER TABLE ONLY public.supplier ALTER COLUMN supplier_id SET DEFAULT nextval('public.supplier_supplier_id_seq'::regclass);
ALTER TABLE ONLY public.users ALTER COLUMN user_id SET DEFAULT nextval('public.users_user_id_seq'::regclass);

ALTER TABLE ONLY public."Batches" ADD CONSTRAINT "Batches_pkey" PRIMARY KEY (batch_id);
ALTER TABLE ONLY public."GoodRecieptItem" ADD CONSTRAINT "GoodRecieptItem_pkey" PRIMARY KEY ("GRN_item_id");
ALTER TABLE ONLY public."GoodReciept" ADD CONSTRAINT "GoodReciept_pkey" PRIMARY KEY ("GRN_id");
ALTER TABLE ONLY public."Location" ADD CONSTRAINT "Location_pkey" PRIMARY KEY (location_id);
ALTER TABLE ONLY public."PO_items" ADD CONSTRAINT "PO_items_pkey" PRIMARY KEY (line_id);
ALTER TABLE ONLY public."Products" ADD CONSTRAINT "Products_pkey" PRIMARY KEY (product_id);
ALTER TABLE ONLY public."PurchaseOrder" ADD CONSTRAINT "PurchaseOrder_pkey" PRIMARY KEY (po_id);
ALTER TABLE ONLY public."Purchase_Forecast" ADD CONSTRAINT "Purchase_Forecast_pkey" PRIMARY KEY ("Forecast_ID");
ALTER TABLE ONLY public."QualityInspection" ADD CONSTRAINT "QualityInspection_pkey" PRIMARY KEY (inspection_id);
ALTER TABLE ONLY public."RFQ_items" ADD CONSTRAINT "RFQ_items_pkey" PRIMARY KEY ("RFQ_item_id");
ALTER TABLE ONLY public."RFQ_supp_item" ADD CONSTRAINT "RFQ_supp_item_pkey" PRIMARY KEY (pfq_item_id);
ALTER TABLE ONLY public."RFQ_supplier" ADD CONSTRAINT "RFQ_supplier_pkey" PRIMARY KEY ("RFQ_sipplier_id");
ALTER TABLE ONLY public."ReplishmentRequest" ADD CONSTRAINT "ReplishmentRequest_pkey" PRIMARY KEY (rep_id);
ALTER TABLE ONLY public."Replishment_routing_rules" ADD CONSTRAINT "Replishment_routing_rules_pkey" PRIMARY KEY (rule_id);
ALTER TABLE ONLY public."Request_for_quotaion" ADD CONSTRAINT "Request_for_quotaion_pkey" PRIMARY KEY ("RFQ_id");
ALTER TABLE ONLY public."ReturnOrder" ADD CONSTRAINT "ReturnOrder_pkey" PRIMARY KEY (return_id);
ALTER TABLE ONLY public."Roles" ADD CONSTRAINT "Roles_pkey" PRIMARY KEY (role_id);
ALTER TABLE ONLY public."Stock_Transfer_Items " ADD CONSTRAINT "Stock_Transfer_Items _pkey" PRIMARY KEY ("tranfer_itemId");
ALTER TABLE ONLY public."Stock_transfers" ADD CONSTRAINT "Stock_transfers_pkey" PRIMARY KEY (transfer_id);
ALTER TABLE ONLY public."Stocktaking_items" ADD CONSTRAINT "Stocktaking_items_pkey" PRIMARY KEY (id);
ALTER TABLE ONLY public."Stocktakings" ADD CONSTRAINT "Stocktakings_pkey" PRIMARY KEY (stocktaking_id);
ALTER TABLE ONLY public."SupplierInvoiceLine" ADD CONSTRAINT "SupplierInvoiceLine_pkey" PRIMARY KEY (line_id);
ALTER TABLE ONLY public."SupplierInvoice" ADD CONSTRAINT "SupplierInvoice_pkey" PRIMARY KEY (invoice_id);
ALTER TABLE ONLY public."SupplierPerformace" ADD CONSTRAINT "SupplierPerformace_pkey" PRIMARY KEY ("SupplierId");
ALTER TABLE ONLY public."SupplierQuotation" ADD CONSTRAINT "SupplierQuotation_pkey" PRIMARY KEY ("quotation_id ");
ALTER TABLE ONLY public."Supplier_Product" ADD CONSTRAINT "Supplier_Product_pkey" PRIMARY KEY (sup_prod_id);
ALTER TABLE ONLY public."Supplier" ADD CONSTRAINT "Supplier_pkey" PRIMARY KEY (supplier_id);
ALTER TABLE ONLY public."Users" ADD CONSTRAINT "Users_pkey" PRIMARY KEY (user_id);

ALTER TABLE ONLY public.batches ADD CONSTRAINT batches_pkey PRIMARY KEY (batch_id);
ALTER TABLE ONLY public.batches_shelves ADD CONSTRAINT batches_shelves_pkey PRIMARY KEY (id);
ALTER TABLE ONLY public.categories ADD CONSTRAINT categories_pkey PRIMARY KEY (cat_id);
ALTER TABLE ONLY public.atc_codes ADD CONSTRAINT atc_codes_pkey PRIMARY KEY (atc_id);
ALTER TABLE ONLY public.ingredients ADD CONSTRAINT ingredients_pkey PRIMARY KEY (id);
ALTER TABLE ONLY public.location ADD CONSTRAINT location_pkey PRIMARY KEY (location_id);
ALTER TABLE ONLY public.location_stock_level ADD CONSTRAINT location_stock_level_pkey PRIMARY KEY (id);
ALTER TABLE ONLY public.measurement_units ADD CONSTRAINT measurement_units_pkey PRIMARY KEY (m_id);
ALTER TABLE ONLY public.movement_log ADD CONSTRAINT movement_log_pkey PRIMARY KEY (movement_id);
ALTER TABLE ONLY public.permission ADD CONSTRAINT permission_pkey PRIMARY KEY (permission_id);
ALTER TABLE ONLY public.product_category ADD CONSTRAINT product_category_pkey PRIMARY KEY (product_id, category_id);
ALTER TABLE ONLY public.products_categories ADD CONSTRAINT products_categories_pkey PRIMARY KEY (cat_id, product_id);
ALTER TABLE ONLY public.products_ingredients ADD CONSTRAINT products_ingredients_pkey PRIMARY KEY (id);
ALTER TABLE ONLY public.products ADD CONSTRAINT products_pkey PRIMARY KEY (product_id);
ALTER TABLE ONLY public.purchase_order ADD CONSTRAINT purchase_order_pkey PRIMARY KEY (po_id);
ALTER TABLE ONLY public.replenishment_request ADD CONSTRAINT replenishment_request_pkey PRIMARY KEY (rep_id);
ALTER TABLE ONLY public.request_for_quotation ADD CONSTRAINT request_for_quotation_pkey PRIMARY KEY (rfq_id);
ALTER TABLE ONLY public."returnOrderItem" ADD CONSTRAINT "returnOrderItem_pkey" PRIMARY KEY ("return_line_id ");
ALTER TABLE ONLY public.rfq_items ADD CONSTRAINT rfq_items_pkey PRIMARY KEY (rfq_item_id);
ALTER TABLE ONLY public.roles ADD CONSTRAINT roles_pkey PRIMARY KEY (role_id);
ALTER TABLE ONLY public.shelves ADD CONSTRAINT shelves_pkey PRIMARY KEY (shelf_id);
ALTER TABLE ONLY public.supplier ADD CONSTRAINT supplier_pkey PRIMARY KEY (supplier_id);
ALTER TABLE ONLY public.users ADD CONSTRAINT users_pkey PRIMARY KEY (user_id);

ALTER TABLE ONLY public.products ADD CONSTRAINT fk4cqhhlaltneekh9iirb74qjbn FOREIGN KEY (measurement_unit_id) REFERENCES public.measurement_units(m_id);
ALTER TABLE ONLY public.product_category ADD CONSTRAINT fk5w81wp3eyugvi2lii94iao3fm FOREIGN KEY (product_id) REFERENCES public.products(product_id);
ALTER TABLE ONLY public.products ADD CONSTRAINT fk_products_atc FOREIGN KEY (atc_id) REFERENCES public.atc_codes(atc_id) ON DELETE SET NULL;
ALTER TABLE ONLY public.batches ADD CONSTRAINT fk6b3gpdbxqj0b3vajhpqm62rmo FOREIGN KEY (location_id) REFERENCES public.location(location_id);
ALTER TABLE ONLY public.location ADD CONSTRAINT fk9s1sco601u8l6ptdxf432h4kb FOREIGN KEY (parent_location_id) REFERENCES public.location(location_id);

ALTER TABLE ONLY public."Batches" ADD CONSTRAINT fk_batches_location FOREIGN KEY (location_id) REFERENCES public."Location"(location_id) ON DELETE RESTRICT;
ALTER TABLE ONLY public."Batches" ADD CONSTRAINT fk_batches_parent FOREIGN KEY (parent_batch_id) REFERENCES public."Batches"(batch_id) ON DELETE SET NULL;
ALTER TABLE ONLY public."Batches" ADD CONSTRAINT fk_batches_product FOREIGN KEY (product_id) REFERENCES public."Products"(product_id) ON DELETE RESTRICT;
ALTER TABLE ONLY public.batches_shelves ADD CONSTRAINT fk_batches_shelves_batch FOREIGN KEY (batch_id) REFERENCES public.batches(batch_id);
ALTER TABLE ONLY public.batches_shelves ADD CONSTRAINT fk_batches_shelves_shelf FOREIGN KEY (shelf_id) REFERENCES public.shelves(shelf_id) ON DELETE CASCADE;
ALTER TABLE ONLY public."Batches" ADD CONSTRAINT fk_batches_supplier FOREIGN KEY (supplier_id) REFERENCES public."Supplier"(supplier_id) ON DELETE SET NULL;

ALTER TABLE ONLY public."GoodReciept" ADD CONSTRAINT fk_gr_po FOREIGN KEY ("PO_id") REFERENCES public."PurchaseOrder"(po_id) ON DELETE SET NULL;
ALTER TABLE ONLY public."GoodRecieptItem" ADD CONSTRAINT fk_gri_batch FOREIGN KEY ("BatchId") REFERENCES public."Batches"(batch_id) ON DELETE SET NULL;
ALTER TABLE ONLY public."GoodRecieptItem" ADD CONSTRAINT fk_gri_po_item FOREIGN KEY ("PO_item_ID") REFERENCES public."PO_items"(line_id) ON DELETE SET NULL;

ALTER TABLE ONLY public."Location" ADD CONSTRAINT fk_location_parent FOREIGN KEY (parent_location) REFERENCES public."Location"(location_id) ON DELETE SET NULL;

ALTER TABLE ONLY public.location_stock_level ADD CONSTRAINT fk_lsl_location FOREIGN KEY (location_id) REFERENCES public."Location"(location_id) ON DELETE CASCADE;
ALTER TABLE ONLY public.location_stock_level ADD CONSTRAINT fk_lsl_product FOREIGN KEY (product_id) REFERENCES public."Products"(product_id) ON DELETE CASCADE;

ALTER TABLE ONLY public.movement_log ADD CONSTRAINT fk_movement_batch FOREIGN KEY ("Batch id") REFERENCES public."Batches"(batch_id) ON DELETE RESTRICT;
ALTER TABLE ONLY public.movement_log ADD CONSTRAINT fk_movement_dest_location FOREIGN KEY (destination_location_id) REFERENCES public."Location"(location_id) ON DELETE SET NULL;
ALTER TABLE ONLY public.movement_log ADD CONSTRAINT fk_movement_src_location FOREIGN KEY (source_location_id) REFERENCES public."Location"(location_id) ON DELETE SET NULL;
ALTER TABLE ONLY public.movement_log ADD CONSTRAINT fk_movement_user FOREIGN KEY (user_id) REFERENCES public."Users"(user_id) ON DELETE SET NULL;

ALTER TABLE ONLY public."PO_items" ADD CONSTRAINT fk_po_items_po FOREIGN KEY (po_id) REFERENCES public."PurchaseOrder"(po_id) ON DELETE CASCADE;
ALTER TABLE ONLY public."PO_items" ADD CONSTRAINT fk_po_items_product FOREIGN KEY (prod_id) REFERENCES public."Products"(product_id) ON DELETE RESTRICT;

ALTER TABLE ONLY public."PurchaseOrder" ADD CONSTRAINT fk_po_requested_by FOREIGN KEY (requested_by) REFERENCES public."Users"(user_id) ON DELETE SET NULL;
ALTER TABLE ONLY public."PurchaseOrder" ADD CONSTRAINT fk_po_supplier FOREIGN KEY (supplier_id) REFERENCES public."Supplier"(supplier_id) ON DELETE SET NULL;

ALTER TABLE ONLY public.products_categories ADD CONSTRAINT fk_products_categories_cat FOREIGN KEY (cat_id) REFERENCES public.categories(cat_id) ON DELETE CASCADE;
ALTER TABLE ONLY public.products_categories ADD CONSTRAINT fk_products_categories_product FOREIGN KEY (product_id) REFERENCES public."Products"(product_id) ON DELETE CASCADE;

ALTER TABLE ONLY public.products_ingredients ADD CONSTRAINT fk_products_ingredients_ingredient FOREIGN KEY (ingredient_id) REFERENCES public.ingredients(id) ON DELETE RESTRICT;
ALTER TABLE ONLY public.products_ingredients ADD CONSTRAINT fk_products_ingredients_product FOREIGN KEY (product_id) REFERENCES public.products(product_id) ON DELETE CASCADE;

ALTER TABLE ONLY public."Products" ADD CONSTRAINT fk_products_measurement_unit FOREIGN KEY (measurement_unit_id) REFERENCES public.measurement_units(m_id) ON DELETE SET NULL;
ALTER TABLE ONLY public."Products" ADD CONSTRAINT fk_products_primary_category FOREIGN KEY ("Category ID") REFERENCES public.categories(cat_id) ON DELETE SET NULL;

ALTER TABLE ONLY public."QualityInspection" ADD CONSTRAINT fk_qi_batch FOREIGN KEY ("BatchId") REFERENCES public."Batches"(batch_id) ON DELETE SET NULL;
ALTER TABLE ONLY public."QualityInspection" ADD CONSTRAINT fk_qi_gr FOREIGN KEY ("GRN_id") REFERENCES public."GoodReciept"("GRN_id") ON DELETE CASCADE;

ALTER TABLE ONLY public."Replishment_routing_rules" ADD CONSTRAINT fk_repl_rules_location FOREIGN KEY (location_id) REFERENCES public."Location"(location_id) ON DELETE CASCADE;

ALTER TABLE ONLY public."ReplishmentRequest" ADD CONSTRAINT fk_replen_req_location FOREIGN KEY (req_loc_id) REFERENCES public."Location"(location_id) ON DELETE RESTRICT;
ALTER TABLE ONLY public."ReplishmentRequest" ADD CONSTRAINT fk_replen_req_product FOREIGN KEY (product_id) REFERENCES public."Products"(product_id) ON DELETE RESTRICT;
ALTER TABLE ONLY public."ReplishmentRequest" ADD CONSTRAINT fk_replen_req_supplier FOREIGN KEY (supplier_id) REFERENCES public."Supplier"(supplier_id) ON DELETE SET NULL;

ALTER TABLE ONLY public."ReturnOrder" ADD CONSTRAINT fk_return_created_by FOREIGN KEY (created_by) REFERENCES public."Users"(user_id) ON DELETE SET NULL;

ALTER TABLE ONLY public."returnOrderItem" ADD CONSTRAINT fk_return_item_batch FOREIGN KEY (batch_id) REFERENCES public."Batches"(batch_id) ON DELETE SET NULL;
ALTER TABLE ONLY public."returnOrderItem" ADD CONSTRAINT fk_return_item_product FOREIGN KEY (prod_id) REFERENCES public."Products"(product_id) ON DELETE RESTRICT;
ALTER TABLE ONLY public."returnOrderItem" ADD CONSTRAINT fk_return_item_return FOREIGN KEY ("return_id ") REFERENCES public."ReturnOrder"(return_id) ON DELETE CASCADE;

ALTER TABLE ONLY public."ReturnOrder" ADD CONSTRAINT fk_return_origin_location FOREIGN KEY (origin_location_id) REFERENCES public."Location"(location_id) ON DELETE RESTRICT;

ALTER TABLE ONLY public."RFQ_items" ADD CONSTRAINT fk_rfq_items_product FOREIGN KEY ("Product_id") REFERENCES public."Products"(product_id) ON DELETE RESTRICT;
ALTER TABLE ONLY public."RFQ_items" ADD CONSTRAINT fk_rfq_items_rfq FOREIGN KEY ("RFQ_id") REFERENCES public."Request_for_quotaion"("RFQ_id") ON DELETE CASCADE;

ALTER TABLE ONLY public."RFQ_supp_item" ADD CONSTRAINT fk_rfq_supp_item_product FOREIGN KEY ("product_id ") REFERENCES public."Products"(product_id) ON DELETE RESTRICT;
ALTER TABLE ONLY public."RFQ_supp_item" ADD CONSTRAINT fk_rfq_supp_item_rfq FOREIGN KEY (rfq_id) REFERENCES public."Request_for_quotaion"("RFQ_id") ON DELETE CASCADE;
ALTER TABLE ONLY public."RFQ_supp_item" ADD CONSTRAINT fk_rfq_supp_item_supplier FOREIGN KEY (supplier_id) REFERENCES public."Supplier"(supplier_id) ON DELETE CASCADE;

ALTER TABLE ONLY public.roles_permission_id ADD CONSTRAINT fk_roles_perm_perm FOREIGN KEY (permission_id) REFERENCES public.permission(permission_id) ON DELETE CASCADE;
ALTER TABLE ONLY public.roles_permission_id ADD CONSTRAINT fk_roles_perm_role FOREIGN KEY (role_id) REFERENCES public."Roles"(role_id) ON DELETE CASCADE;

ALTER TABLE ONLY public.shelves ADD CONSTRAINT fk_shelves_location FOREIGN KEY (location_id) REFERENCES public.location(location_id) ON DELETE CASCADE;

ALTER TABLE ONLY public."SupplierInvoice" ADD CONSTRAINT fk_si_po FOREIGN KEY (po_id) REFERENCES public."PurchaseOrder"(po_id) ON DELETE SET NULL;
ALTER TABLE ONLY public."SupplierInvoice" ADD CONSTRAINT fk_si_supplier FOREIGN KEY (supplier_id) REFERENCES public."Supplier"(supplier_id) ON DELETE SET NULL;

ALTER TABLE ONLY public."SupplierInvoiceLine" ADD CONSTRAINT fk_sil_invoice FOREIGN KEY (invoice_id) REFERENCES public."SupplierInvoice"(invoice_id) ON DELETE CASCADE;
ALTER TABLE ONLY public."SupplierInvoiceLine" ADD CONSTRAINT fk_sil_product FOREIGN KEY (prod_id) REFERENCES public."Products"(product_id) ON DELETE RESTRICT;

ALTER TABLE ONLY public."Stocktaking_items" ADD CONSTRAINT fk_stocktaking_items_product FOREIGN KEY ("Product ID") REFERENCES public."Products"(product_id) ON DELETE RESTRICT;
ALTER TABLE ONLY public."Stocktaking_items" ADD CONSTRAINT fk_stocktaking_items_session FOREIGN KEY (stocktaking_id) REFERENCES public."Stocktakings"(stocktaking_id) ON DELETE CASCADE;

ALTER TABLE ONLY public."Stocktakings" ADD CONSTRAINT fk_stocktakings_user FOREIGN KEY ("User ID") REFERENCES public."Users"(user_id) ON DELETE SET NULL;

ALTER TABLE ONLY public."Supplier_Product" ADD CONSTRAINT fk_supplier_product_product FOREIGN KEY (product_id) REFERENCES public."Products"(product_id) ON DELETE CASCADE;
ALTER TABLE ONLY public."Supplier_Product" ADD CONSTRAINT fk_supplier_product_supplier FOREIGN KEY (supplier_id) REFERENCES public."Supplier"(supplier_id) ON DELETE CASCADE;

ALTER TABLE ONLY public."SupplierQuotation" ADD CONSTRAINT fk_supplier_quotation_rfq FOREIGN KEY (rfq_id) REFERENCES public."Request_for_quotaion"("RFQ_id") ON DELETE SET NULL;
ALTER TABLE ONLY public."SupplierQuotation" ADD CONSTRAINT fk_supplier_quotation_supplier FOREIGN KEY (supplier_id) REFERENCES public."Supplier"(supplier_id) ON DELETE SET NULL;

ALTER TABLE ONLY public."Stock_Transfer_Items " ADD CONSTRAINT fk_transfer_items_batch FOREIGN KEY (batch_id) REFERENCES public."Batches"(batch_id) ON DELETE SET NULL;
ALTER TABLE ONLY public."Stock_Transfer_Items " ADD CONSTRAINT fk_transfer_items_product FOREIGN KEY (product_id) REFERENCES public."Products"(product_id) ON DELETE RESTRICT;
ALTER TABLE ONLY public."Stock_Transfer_Items " ADD CONSTRAINT fk_transfer_items_transfer FOREIGN KEY ("transfer_Id") REFERENCES public."Stock_transfers"(transfer_id) ON DELETE CASCADE;

ALTER TABLE ONLY public."Stock_transfers" ADD CONSTRAINT fk_transfers_from_location FOREIGN KEY ("fromId") REFERENCES public."Location"(location_id) ON DELETE RESTRICT;
ALTER TABLE ONLY public."Stock_transfers" ADD CONSTRAINT fk_transfers_to_location FOREIGN KEY ("toId") REFERENCES public."Location"(location_id) ON DELETE RESTRICT;

ALTER TABLE ONLY public."Users" ADD CONSTRAINT fk_users_location FOREIGN KEY (location_id) REFERENCES public."Location"(location_id) ON DELETE SET NULL;
ALTER TABLE ONLY public."Users" ADD CONSTRAINT fk_users_role FOREIGN KEY (role_id) REFERENCES public."Roles"(role_id) ON DELETE SET NULL;

ALTER TABLE ONLY public.batches ADD CONSTRAINT fkc9xvuu85koky0hghrf0y419or FOREIGN KEY (parent_batch_id) REFERENCES public.batches(batch_id);
ALTER TABLE ONLY public.product_category ADD CONSTRAINT fkdswxvx2nl2032yjv609r29sdr FOREIGN KEY (category_id) REFERENCES public.categories(cat_id);
ALTER TABLE ONLY public.location ADD CONSTRAINT fkfcm7ob5lmu50jyvpwbhy82lwt FOREIGN KEY (parent_location) REFERENCES public.location(location_id);
ALTER TABLE ONLY public.batches ADD CONSTRAINT fkjb38v1mk479a6t6ay2mewo03m FOREIGN KEY (product_id) REFERENCES public.products(product_id);
ALTER TABLE ONLY public.rfq_items ADD CONSTRAINT fkkb6bm2sql45d0h4wsx58tj7w9 FOREIGN KEY (rfq_id) REFERENCES public.request_for_quotation(rfq_id);
ALTER TABLE ONLY public.users ADD CONSTRAINT fkp56c1712k691lhsyewcssf40f FOREIGN KEY (role_id) REFERENCES public.roles(role_id);