-- Migration Script to add ATC Codes
-- Run this on existing databases

CREATE TABLE IF NOT EXISTS public.atc_codes (
    atc_id SERIAL PRIMARY KEY,
    code VARCHAR(20) NOT NULL UNIQUE,
    name VARCHAR(255) NOT NULL,
    description TEXT
);

ALTER TABLE public.products
ADD COLUMN atc_id INTEGER;

ALTER TABLE public.products
ADD CONSTRAINT fk_product_atc 
FOREIGN KEY (atc_id) REFERENCES public.atc_codes(atc_id) ON DELETE SET NULL;
