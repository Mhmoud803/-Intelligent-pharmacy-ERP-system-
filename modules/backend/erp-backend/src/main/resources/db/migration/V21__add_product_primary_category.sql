ALTER TABLE products ADD COLUMN primary_category_id INTEGER REFERENCES categories(cat_id);
