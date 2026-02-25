-- ============================================================
-- V6: Multi-Node Pharmacy Inventory Orchestration
-- Creates: inventory_node, node_stock, stock_request
-- ============================================================

-- ─── 1. Inventory Node (pharmacy branch) ────────────────────

CREATE TABLE IF NOT EXISTS inventory_node (
    id            BIGSERIAL PRIMARY KEY,
    name          VARCHAR(150) NOT NULL UNIQUE,
    warehouse_id  BIGINT       NOT NULL REFERENCES warehouse(id),
    location      VARCHAR(255),
    active        BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMP    NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_node_warehouse ON inventory_node(warehouse_id);

-- ─── 2. Node Stock ──────────────────────────────────────────

CREATE TABLE IF NOT EXISTS node_stock (
    id                  BIGSERIAL PRIMARY KEY,
    node_id             BIGINT  NOT NULL REFERENCES inventory_node(id),
    product_id          INTEGER NOT NULL REFERENCES products(product_id),
    available_quantity   INTEGER NOT NULL DEFAULT 0 CHECK (available_quantity >= 0),
    UNIQUE(node_id, product_id)
);

CREATE INDEX IF NOT EXISTS idx_ns_node    ON node_stock(node_id);
CREATE INDEX IF NOT EXISTS idx_ns_product ON node_stock(product_id);

-- ─── 3. Stock Request ───────────────────────────────────────

CREATE TABLE IF NOT EXISTS stock_request (
    id                  BIGSERIAL PRIMARY KEY,
    node_id             BIGINT  NOT NULL REFERENCES inventory_node(id),
    product_id          INTEGER NOT NULL REFERENCES products(product_id),
    requested_quantity   INTEGER NOT NULL CHECK (requested_quantity > 0),
    status              VARCHAR(30) NOT NULL DEFAULT 'PENDING'
                            CHECK (status IN ('PENDING', 'FULFILLED', 'REDIRECTED', 'ESCALATED')),
    source_description  VARCHAR(255),
    created_at          TIMESTAMP NOT NULL DEFAULT NOW(),
    resolved_at         TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_sr_node    ON stock_request(node_id);
CREATE INDEX IF NOT EXISTS idx_sr_status  ON stock_request(status);

-- ─── 4. Seed mock nodes ─────────────────────────────────────

INSERT INTO inventory_node (name, warehouse_id, location, active)
SELECT 'صيدلية الفرع الشرقي',
       (SELECT id FROM warehouse WHERE name = 'المستودع الرئيسي' LIMIT 1),
       'المنطقة الشرقية - شارع الملك فهد',
       TRUE
WHERE NOT EXISTS (SELECT 1 FROM inventory_node WHERE name = 'صيدلية الفرع الشرقي');

INSERT INTO inventory_node (name, warehouse_id, location, active)
SELECT 'صيدلية الفرع الغربي',
       (SELECT id FROM warehouse WHERE name = 'المستودع الرئيسي' LIMIT 1),
       'المنطقة الغربية - شارع التحلية',
       TRUE
WHERE NOT EXISTS (SELECT 1 FROM inventory_node WHERE name = 'صيدلية الفرع الغربي');

INSERT INTO inventory_node (name, warehouse_id, location, active)
SELECT 'صيدلية وسط المدينة',
       (SELECT id FROM warehouse WHERE name = 'مستودع الفرع' LIMIT 1),
       'وسط المدينة - المجمع التجاري',
       TRUE
WHERE NOT EXISTS (SELECT 1 FROM inventory_node WHERE name = 'صيدلية وسط المدينة');

-- ─── 5. Seed node stock (initial quantities) ────────────────

INSERT INTO node_stock (node_id, product_id, available_quantity)
SELECT n.id, p.product_id, 80
FROM inventory_node n, products p
WHERE n.name = 'صيدلية الفرع الشرقي' AND p.name = 'Paracetamol 500mg'
ON CONFLICT (node_id, product_id) DO NOTHING;

INSERT INTO node_stock (node_id, product_id, available_quantity)
SELECT n.id, p.product_id, 20
FROM inventory_node n, products p
WHERE n.name = 'صيدلية الفرع الشرقي' AND p.name = 'Amoxicillin 250mg'
ON CONFLICT (node_id, product_id) DO NOTHING;

INSERT INTO node_stock (node_id, product_id, available_quantity)
SELECT n.id, p.product_id, 150
FROM inventory_node n, products p
WHERE n.name = 'صيدلية الفرع الغربي' AND p.name = 'Paracetamol 500mg'
ON CONFLICT (node_id, product_id) DO NOTHING;

INSERT INTO node_stock (node_id, product_id, available_quantity)
SELECT n.id, p.product_id, 60
FROM inventory_node n, products p
WHERE n.name = 'صيدلية الفرع الغربي' AND p.name = 'Amoxicillin 250mg'
ON CONFLICT (node_id, product_id) DO NOTHING;

INSERT INTO node_stock (node_id, product_id, available_quantity)
SELECT n.id, p.product_id, 10
FROM inventory_node n, products p
WHERE n.name = 'صيدلية وسط المدينة' AND p.name = 'Vitamin C 1000mg'
ON CONFLICT (node_id, product_id) DO NOTHING;

INSERT INTO node_stock (node_id, product_id, available_quantity)
SELECT n.id, p.product_id, 5
FROM inventory_node n, products p
WHERE n.name = 'صيدلية وسط المدينة' AND p.name = 'Insulin Regular'
ON CONFLICT (node_id, product_id) DO NOTHING;
