-- V50: Create PointOfSale table for auto-provisioning
CREATE TABLE IF NOT EXISTS point_of_sale (
    id UUID PRIMARY KEY,
    location_id UUID NOT NULL,
    name VARCHAR(255) NOT NULL,
    status VARCHAR(50) NOT NULL,
    created_at TIMESTAMP WITHOUT TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITHOUT TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_pos_location FOREIGN KEY (location_id) REFERENCES location (location_id) ON DELETE CASCADE
);
