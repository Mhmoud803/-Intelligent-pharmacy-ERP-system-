-- Ensure there is a default category
INSERT INTO categories (name, description)
SELECT 'General', 'General category for uncategorized products'
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE name = 'General');

-- Assign missing primary_category_id to the first available category
UPDATE products
SET primary_category_id = (SELECT cat_id FROM categories ORDER BY cat_id LIMIT 1)
WHERE primary_category_id IS NULL;

-- Assign missing manufacturer to a pharmaceutical company
UPDATE products
SET manufacturer = CASE
    WHEN product_id % 5 = 0 THEN 'Pharco'
    WHEN product_id % 5 = 1 THEN 'Amoun'
    WHEN product_id % 5 = 2 THEN 'Eva Pharma'
    WHEN product_id % 5 = 3 THEN 'Pfizer'
    ELSE 'GSK'
END
WHERE manufacturer IS NULL;
