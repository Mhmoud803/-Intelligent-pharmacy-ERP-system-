#!/bin/bash

# Script to apply database fixes
# Usage: ./apply_database_fixes.sh

set -e

DB_NAME=${DB_NAME:-pharmacy}
DB_USER=${DB_USER:-postgres}
DB_PASSWORD=${DB_PASSWORD:-Mo17112003}

echo "=========================================="
echo "Applying Database Fixes"
echo "=========================================="
echo "Database: $DB_NAME"
echo "User: $DB_USER"
echo ""

# Export password for psql
export PGPASSWORD="$DB_PASSWORD"

# Try to connect and apply fixes
echo "Applying fixes..."
if psql -U "$DB_USER" -d "$DB_NAME" -f fix_database_bugs.sql; then
    echo ""
    echo "✅ Database fixes applied successfully!"
    echo ""
    echo "Verifying changes..."
    psql -U "$DB_USER" -d "$DB_NAME" -c "
        SELECT 
            table_name, 
            column_name, 
            data_type 
        FROM information_schema.columns 
        WHERE table_name IN ('purchase_order', 'request_for_quotation', 'rfq_quotation', 'rfq_quotation_item')
        AND column_name IN ('po_number', 'total_amount', 'status', 'rfq_id')
        ORDER BY table_name, column_name;
    "
else
    echo "❌ Failed to apply fixes. Please check the error messages above."
    exit 1
fi

echo ""
echo "=========================================="
echo "Done!"
echo "=========================================="

