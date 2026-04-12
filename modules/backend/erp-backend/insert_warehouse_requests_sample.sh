#!/bin/bash

# Script to insert sample warehouse requests
# Usage: ./insert_warehouse_requests_sample.sh

set -e

DB_NAME=${DB_NAME:-pharmacy}
DB_USER=${DB_USER:-postgres}
DB_PASSWORD=${DB_PASSWORD:-Mo17112003}
DB_HOST=${DB_HOST:-localhost}

echo "=========================================="
echo "Inserting Sample Warehouse Requests"
echo "=========================================="
echo "Database: $DB_NAME"
echo "User: $DB_USER"
echo "Host: $DB_HOST"
echo ""

# Export password for psql
export PGPASSWORD="$DB_PASSWORD"

# Try to insert data
echo "Inserting sample warehouse requests..."
if psql -h "$DB_HOST" -U "$DB_USER" -d "$DB_NAME" -f insert_warehouse_requests_sample.sql; then
    echo ""
    echo "✅ Sample warehouse requests inserted successfully!"
    echo ""
    echo "Summary:"
    psql -h "$DB_HOST" -U "$DB_USER" -d "$DB_NAME" -c "
        SELECT 
            COUNT(*) FILTER (WHERE status::text = 'OPEN') as pending_requests,
            COUNT(*) FILTER (WHERE status::text = 'APPROVED') as approved_requests,
            COUNT(*) FILTER (WHERE status::text = 'REJECTED') as rejected_requests,
            COUNT(*) as total_requests
        FROM replenishment_request
        WHERE rep_id >= (SELECT COALESCE(MAX(rep_id) - 11, 1) FROM replenishment_request);
    "
else
    echo "❌ Failed to insert data. Please check the error messages above."
    exit 1
fi

echo ""
echo "=========================================="
echo "Done!"
echo "=========================================="

