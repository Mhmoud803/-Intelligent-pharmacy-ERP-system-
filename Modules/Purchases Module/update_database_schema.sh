#!/bin/bash

# Script to update Supplier table column sizes in PostgreSQL
# This fixes the "value too long for type character varying(30)" error

echo "=========================================="
echo "Updating Supplier Table Schema"
echo "=========================================="
echo ""

# Database connection details (update if needed)
DB_NAME="pharmacy_erp"
DB_USER="mahmoud"
DB_HOST="localhost"
DB_PORT="5432"

echo "Connecting to database: $DB_NAME"
echo "User: $DB_USER"
echo ""

# Check if database exists
if ! psql -U "$DB_USER" -h "$DB_HOST" -p "$DB_PORT" -lqt | cut -d \| -f 1 | grep -qw "$DB_NAME"; then
    echo "❌ Database '$DB_NAME' does not exist!"
    echo "Creating database..."
    psql -U "$DB_USER" -h "$DB_HOST" -p "$DB_PORT" -d postgres -c "CREATE DATABASE $DB_NAME;"
    echo "✅ Database created!"
    echo ""
fi

echo "Updating column sizes..."
echo ""

# Run the migration
psql -U "$DB_USER" -h "$DB_HOST" -p "$DB_PORT" -d "$DB_NAME" << EOF

-- Update supplier_name from VARCHAR(30) to VARCHAR(100)
ALTER TABLE IF EXISTS supplier 
    ALTER COLUMN supplier_name TYPE VARCHAR(100);

-- Update supplier_email from VARCHAR(30) to VARCHAR(100)
ALTER TABLE IF EXISTS supplier 
    ALTER COLUMN supplier_email TYPE VARCHAR(100);

-- Update country from VARCHAR(30) to VARCHAR(50)
ALTER TABLE IF EXISTS supplier 
    ALTER COLUMN country TYPE VARCHAR(50);

-- Update currency from VARCHAR(30) to VARCHAR(10)
ALTER TABLE IF EXISTS supplier 
    ALTER COLUMN currency TYPE VARCHAR(10);

EOF

if [ $? -eq 0 ]; then
    echo ""
    echo "✅ Schema updated successfully!"
    echo ""
    echo "Verifying column sizes..."
    psql -U "$DB_USER" -h "$DB_HOST" -p "$DB_PORT" -d "$DB_NAME" -c "
        SELECT column_name, data_type, character_maximum_length 
        FROM information_schema.columns 
        WHERE table_name = 'supplier' 
        AND column_name IN ('supplier_name', 'supplier_email', 'country', 'currency', 'supplier_phone')
        ORDER BY column_name;
    "
    echo ""
    echo "✅ Done! You can now restart your Spring Boot application."
else
    echo ""
    echo "❌ Error updating schema. Please check the error messages above."
    exit 1
fi

