#!/bin/bash

# =====================================================
# Low Stock Test Data Seeder Script
# =====================================================
# Usage: ./seed_low_stock_test_data.sh
# 
# This script seeds test data for the Low Stock Alerts page.
# It is IDEMPOTENT - safe to run multiple times.
# =====================================================

set -e

# Database configuration
DB_NAME=${DB_NAME:-pharmacy}
DB_USER=${DB_USER:-postgres}
DB_PASSWORD=${DB_PASSWORD:-Mo17112003}
DB_HOST=${DB_HOST:-localhost}

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
SQL_FILE="$SCRIPT_DIR/seed_low_stock_test_data.sql"

echo ""
echo "╔════════════════════════════════════════════════════════════╗"
echo "║           LOW STOCK TEST DATA SEEDER                       ║"
echo "╠════════════════════════════════════════════════════════════╣"
echo "║  Database: $DB_NAME"
echo "║  User: $DB_USER"
echo "║  Host: $DB_HOST"
echo "╚════════════════════════════════════════════════════════════╝"
echo ""

# Export password for psql
export PGPASSWORD="$DB_PASSWORD"

# Run the SQL file
echo "🔄 Seeding low stock test data..."
echo ""

if psql -h "$DB_HOST" -U "$DB_USER" -d "$DB_NAME" -f "$SQL_FILE"; then
    echo ""
    echo "╔════════════════════════════════════════════════════════════╗"
    echo "║  ✅ LOW STOCK TEST DATA SEEDED SUCCESSFULLY!               ║"
    echo "╠════════════════════════════════════════════════════════════╣"
    echo "║                                                            ║"
    echo "║  The following products now have LOW STOCK:                ║"
    echo "║                                                            ║"
    echo "║  ID   | Product              | Stock | Status              ║"
    echo "║  -----+----------------------+-------+-------------------  ║"
    echo "║  101  | باراسيتامول 500 ملغ     | 0     | نفاد كامل (CRITICAL)  ║"
    echo "║  102  | أموكسيسيلين 500 ملغ    | 0     | نفاد كامل (CRITICAL)  ║"
    echo "║  103  | إيبوبروفين 400 ملغ     | 3     | منخفض جداً            ║"
    echo "║  104  | فيتامين د3 1000 وحدة  | 5     | منخفض جداً            ║"
    echo "║  105  | أوميبرازول 20 ملغ      | 7     | منخفض                ║"
    echo "║  106  | ميتفورمين 500 ملغ      | 2     | منخفض جداً            ║"
    echo "║  107  | أسبرين 100 ملغ        | 8     | منخفض                ║"
    echo "║                                                            ║"
    echo "║  Normal stock (for filtering comparison):                  ║"
    echo "║  108-111: 25-200 units each                               ║"
    echo "║                                                            ║"
    echo "║  Threshold: 10 units (default)                            ║"
    echo "╚════════════════════════════════════════════════════════════╝"
    echo ""
    echo "🚀 You can now test the Low Stock Alerts page!"
    echo ""
else
    echo ""
    echo "❌ Failed to seed data using password authentication."
    echo ""
    echo "Trying with sudo..."
    
    if sudo -u postgres psql -d "$DB_NAME" -f "$SQL_FILE"; then
        echo ""
        echo "✅ Low stock test data seeded successfully (using sudo)!"
        echo ""
    else
        echo ""
        echo "❌ Failed to seed test data. Please check:"
        echo "   1. PostgreSQL is running"
        echo "   2. Database '$DB_NAME' exists"
        echo "   3. User '$DB_USER' has permissions"
        echo ""
        exit 1
    fi
fi

