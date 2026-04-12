#!/bin/bash

# Database Connection Checker
echo "=========================================="
echo "Database Connection Checker"
echo "=========================================="
echo ""

DB_NAME=${DB_NAME:-pharmacy}
DB_USERNAME=${DB_USERNAME:-postgres}
DB_PASSWORD=${DB_PASSWORD:-Mo17112003}

echo "Testing connection with:"
echo "  Database: $DB_NAME"
echo "  Username: $DB_USERNAME"
echo "  Password: [HIDDEN]"
echo ""

# Test connection
if PGPASSWORD="$DB_PASSWORD" psql -U "$DB_USERNAME" -h localhost -d "$DB_NAME" -c "SELECT version();" 2>&1; then
    echo ""
    echo "✅ Connection successful!"
    echo ""
    echo "Listing tables:"
    PGPASSWORD="$DB_PASSWORD" psql -U "$DB_USERNAME" -h localhost -d "$DB_NAME" -c "\dt" 2>&1 | head -30
else
    echo ""
    echo "❌ Connection failed!"
    echo ""
    echo "Troubleshooting:"
    echo "  1. Check if PostgreSQL is running: sudo systemctl status postgresql"
    echo "  2. Check if database exists: sudo -u postgres psql -c '\l'"
    echo "  3. Try different password: export DB_PASSWORD=your_password && ./check-database.sh"
    echo "  4. Create database if missing: sudo -u postgres createdb pharmacy"
fi

