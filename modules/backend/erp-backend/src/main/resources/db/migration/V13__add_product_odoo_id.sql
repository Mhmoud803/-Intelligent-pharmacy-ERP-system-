ALTER TABLE products
    ADD COLUMN IF NOT EXISTS odoo_product_id INTEGER;

CREATE INDEX IF NOT EXISTS idx_products_odoo_product_id ON products(odoo_product_id);
