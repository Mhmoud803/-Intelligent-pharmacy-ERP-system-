#!/bin/bash

# Script to insert sample inventory data
# Usage: ./insert_inventory_sample_data.sh

set -e

DB_NAME=${DB_NAME:-pharmacy}
DB_USER=${DB_USER:-postgres}
DB_PASSWORD=${DB_PASSWORD:-Mo17112003}

echo "=========================================="
echo "Inserting Sample Inventory Data"
echo "=========================================="
echo "Database: $DB_NAME"
echo "User: $DB_USER"
echo ""

# Export password for psql
export PGPASSWORD="$DB_PASSWORD"

# Try to insert data using host connection (works with password authentication)
echo "Inserting sample data..."
if psql -h localhost -U "$DB_USER" -d "$DB_NAME" -f insert_inventory_sample_data.sql; then
    echo ""
    echo "✅ Sample inventory data inserted successfully!"
    echo ""
    echo "Summary:"
    psql -h localhost -U "$DB_USER" -d "$DB_NAME" -c "
        SELECT 
            'Products' as table_name, COUNT(*) as count FROM products
        UNION ALL
        SELECT 'Categories', COUNT(*) FROM categories
        UNION ALL
        SELECT 'Locations', COUNT(*) FROM location
        UNION ALL
        SELECT 'Stock Levels', COUNT(*) FROM location_stock_level
        UNION ALL
        SELECT 'Batches', COUNT(*) FROM batches;
    "
else
    echo "❌ Failed to insert data. Please check the error messages above."
    echo ""
    echo "Trying alternative method with sudo..."
    if sudo -u postgres psql -d "$DB_NAME" -f insert_inventory_sample_data.sql; then
        echo ""
        echo "✅ Sample inventory data inserted successfully (using sudo)!"
    else
        exit 1
    fi
fi

echo ""
echo "=========================================="
echo "Done!"
echo "=========================================="

