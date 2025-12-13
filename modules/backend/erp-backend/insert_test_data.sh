#!/bin/bash

# Script to insert Purchase Order test data
# This handles PostgreSQL authentication automatically

echo "=========================================="
echo "Inserting Purchase Order Test Data"
echo "=========================================="
echo ""

# Try different authentication methods
DB_NAME=${DB_NAME:-pharmacy}
DB_USERNAME=${DB_USERNAME:-postgres}
DB_PASSWORD=${DB_PASSWORD:-Mo17112003}

# Method 1: Try with password from environment
if [ -n "$DB_PASSWORD" ]; then
    echo "Using password from environment..."
    PGPASSWORD="$DB_PASSWORD" psql -U "$DB_USERNAME" -h localhost -d "$DB_NAME" -f purchase_order_test_data.sql
    if [ $? -eq 0 ]; then
        echo ""
        echo "✅ Test data inserted successfully!"
        exit 0
    fi
fi

# Method 2: Try with sudo (peer authentication)
echo "Trying with sudo (peer authentication)..."
sudo -u postgres psql -d "$DB_NAME" -f "$(pwd)/purchase_order_test_data.sql"
if [ $? -eq 0 ]; then
    echo ""
    echo "✅ Test data inserted successfully!"
    exit 0
fi

# Method 3: Prompt for password
echo ""
echo "Please enter your PostgreSQL password:"
read -sp "Password: " DB_PASSWORD
echo ""
export PGPASSWORD="$DB_PASSWORD"

psql -U "$DB_USERNAME" -h localhost -d "$DB_NAME" -f purchase_order_test_data.sql

if [ $? -eq 0 ]; then
    echo ""
    echo "✅ Test data inserted successfully!"
    echo ""
    echo "Verifying data..."
    psql -U "$DB_USERNAME" -h localhost -d "$DB_NAME" -c "SELECT status, COUNT(*) as count FROM purchase_order WHERE po_number BETWEEN 1001 AND 1010 GROUP BY status ORDER BY status;"
else
    echo ""
    echo "❌ Failed to insert test data"
    echo ""
    echo "Troubleshooting:"
    echo "  1. Ensure PostgreSQL is running"
    echo "  2. Ensure database '$DB_NAME' exists"
    echo "  3. Check password is correct"
    echo "  4. Try: export DB_PASSWORD=your_password && ./insert_test_data.sh"
    exit 1
fi

