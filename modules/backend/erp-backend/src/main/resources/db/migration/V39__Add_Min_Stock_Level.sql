-- Add min_stock_level column if it doesn't exist
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM information_schema.tables WHERE table_name = 'stock_level') THEN
        IF NOT EXISTS (
            SELECT 1 FROM information_schema.columns 
            WHERE table_name = 'stock_level' AND column_name = 'min_stock_level'
        ) THEN
            ALTER TABLE stock_level ADD COLUMN min_stock_level INTEGER DEFAULT 0;
        END IF;
    END IF;
END $$;
