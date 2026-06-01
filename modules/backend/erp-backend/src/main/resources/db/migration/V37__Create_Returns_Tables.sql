CREATE TABLE IF NOT EXISTS purchase_return (
    return_id BIGSERIAL PRIMARY KEY,
    po_id BIGINT NOT NULL,
    gr_id BIGINT,
    supplier_id BIGINT NOT NULL,
    return_date DATE NOT NULL,
    reason VARCHAR(500),
    status VARCHAR(50) DEFAULT 'COMPLETED'
);

CREATE TABLE IF NOT EXISTS purchase_return_items (
    id BIGSERIAL PRIMARY KEY,
    return_id BIGINT NOT NULL REFERENCES purchase_return(return_id) ON DELETE CASCADE,
    product_id UUID NOT NULL,
    location_id UUID NOT NULL,
    quantity INTEGER NOT NULL
);

CREATE TABLE IF NOT EXISTS warehouse_return (
    return_id BIGSERIAL PRIMARY KEY,
    transfer_id BIGINT NOT NULL,
    return_date DATE NOT NULL,
    status VARCHAR(50) NOT NULL
);

CREATE TABLE IF NOT EXISTS warehouse_return_item (
    item_id BIGSERIAL PRIMARY KEY,
    return_id BIGINT NOT NULL REFERENCES warehouse_return(return_id) ON DELETE CASCADE,
    product_id UUID NOT NULL,
    location_id UUID NOT NULL,
    quantity INTEGER NOT NULL
);
