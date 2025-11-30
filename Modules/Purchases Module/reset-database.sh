#!/bin/bash

# Database Reset Script for Pharmacy ERP System
# This script drops and recreates the database to ensure clean state

set -e

DB_NAME="pharmacy_erp"
DB_USER="mahmoud"
DB_HOST="localhost"
DB_PORT="5432"

echo "⚠️  WARNING: This will DROP all tables in the database!"
echo "Press Ctrl+C to cancel, or Enter to continue..."
read

echo "🔄 Resetting database: $DB_NAME"

# Connect to PostgreSQL and drop all tables
psql -h $DB_HOST -p $DB_PORT -U $DB_USER -d $DB_NAME <<EOF
-- Drop all tables in correct order (child tables first)
DROP TABLE IF EXISTS RFQ_items CASCADE;
DROP TABLE IF EXISTS Request_for_quotaion CASCADE;
DROP TABLE IF EXISTS Purchase_Order CASCADE;
DROP TABLE IF EXISTS supplier CASCADE;
DROP TABLE IF EXISTS ReplishmentRequest CASCADE;

-- Drop any other related tables if they exist
DROP TABLE IF EXISTS RFQ_supplier CASCADE;
DROP TABLE IF EXISTS RFQ_supp_item CASCADE;

-- Now you can run schema.sql or let Hibernate create tables
EOF

echo "✅ Database reset complete!"
echo "📝 Next steps:"
echo "   1. Run schema.sql to create tables, OR"
echo "   2. Start the application and let Hibernate create tables with ddl-auto=update"
echo ""
echo "⚠️  Note: Make sure Request_for_quotaion is created BEFORE RFQ_items"

