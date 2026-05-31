-- Drop the old tables. CASCADE is required because of foreign keys referencing them.
-- WARNING: This will destroy all data in these tables. As this is development, it is deemed acceptable.
DROP TABLE IF EXISTS location_stock_level CASCADE;
DROP TABLE IF EXISTS batches CASCADE;
DROP TABLE IF EXISTS products CASCADE;
DROP TABLE IF EXISTS location CASCADE;
DROP TABLE IF EXISTS auth_users CASCADE;

-- Create auth_users
CREATE TABLE auth_users (
    id UUID PRIMARY KEY,
    location_id UUID,
    email VARCHAR(255) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    role VARCHAR(50) NOT NULL
);

-- Create location
CREATE TABLE location (
    location_id UUID PRIMARY KEY,
    location_name VARCHAR(50) NOT NULL,
    location_type VARCHAR(20) NOT NULL,
    is_direct_to_main BOOLEAN,
    address VARCHAR(255),
    status VARCHAR(20),
    parent_location_id UUID,
    FOREIGN KEY (parent_location_id) REFERENCES location(location_id)
);

-- Create products
CREATE TABLE products (
    product_id UUID PRIMARY KEY,
    name VARCHAR(40) NOT NULL,
    barcode VARCHAR(130),
    odoo_product_id INTEGER,
    sku VARCHAR(64),
    scientific_name VARCHAR(40),
    description TEXT,
    manufacturer VARCHAR(255),
    cost INTEGER,
    selling_price INTEGER,
    is_drug BOOLEAN,
    controlled_substance BOOLEAN,
    safety_stock_min INTEGER,
    reorder_quantity INTEGER,
    preferred_supplier_id INTEGER,
    measurement_unit_id INTEGER,
    atc_id INTEGER,
    primary_category_id INTEGER
);

-- Create batches (Global Master Data - Removed location/quantity)
CREATE TABLE batches (
    batch_id UUID PRIMARY KEY,
    product_id UUID NOT NULL,
    batch_number VARCHAR(50),
    cost INTEGER,
    supplier_id INTEGER,
    manufacturing_date DATE,
    expiry_date DATE,
    receiving_date DATE,
    alert_date DATE,
    clearance_date DATE,
    clearance_reason VARCHAR(500),
    parent_batch_id UUID,
    FOREIGN KEY (product_id) REFERENCES products(product_id),
    FOREIGN KEY (parent_batch_id) REFERENCES batches(batch_id)
);

-- Create warehouse_stock
CREATE TABLE warehouse_stock (
    id UUID PRIMARY KEY,
    location_id UUID NOT NULL,
    batch_id UUID NOT NULL,
    quantity INTEGER NOT NULL,
    UNIQUE(location_id, batch_id),
    FOREIGN KEY (location_id) REFERENCES location(location_id),
    FOREIGN KEY (batch_id) REFERENCES batches(batch_id)
);

-- Create pharmacy_inventory
CREATE TABLE pharmacy_inventory (
    id UUID PRIMARY KEY,
    location_id UUID NOT NULL,
    batch_id UUID NOT NULL,
    quantity INTEGER NOT NULL,
    UNIQUE(location_id, batch_id),
    FOREIGN KEY (location_id) REFERENCES location(location_id),
    FOREIGN KEY (batch_id) REFERENCES batches(batch_id)
);
