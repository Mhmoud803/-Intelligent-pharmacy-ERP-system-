#!/bin/bash

# ERP Backend Runner Script
# This script helps you run the backend with the correct database configuration

echo "=========================================="
echo "ERP Backend Runner"
echo "=========================================="
echo ""

# Set default values
DB_NAME=${DB_NAME:-pharmacy}
DB_USERNAME=${DB_USERNAME:-postgres}
DB_PASSWORD=${DB_PASSWORD:-Mo17112003}

# Check if DB_PASSWORD is provided
if [ -z "$DB_PASSWORD" ] || [ "$DB_PASSWORD" = "Mo17112003" ]; then
    echo "⚠️  Using default password. If connection fails, set DB_PASSWORD environment variable."
    echo "   Example: export DB_PASSWORD=your_password"
    echo ""
fi

# Test database connection
echo "Testing database connection..."
if PGPASSWORD="$DB_PASSWORD" psql -U "$DB_USERNAME" -h localhost -d "$DB_NAME" -c "SELECT 1;" > /dev/null 2>&1; then
    echo "✅ Database connection successful!"
else
    echo "❌ Database connection failed!"
    echo ""
    echo "Please ensure:"
    echo "  1. PostgreSQL is running"
    echo "  2. Database '$DB_NAME' exists"
    echo "  3. User '$DB_USERNAME' has access"
    echo "  4. Password is correct (set DB_PASSWORD if different)"
    echo ""
    read -p "Do you want to continue anyway? (y/n) " -n 1 -r
    echo
    if [[ ! $REPLY =~ ^[Yy]$ ]]; then
        exit 1
    fi
fi

echo ""
echo "Starting Spring Boot application..."
echo "Database: $DB_NAME"
echo "Username: $DB_USERNAME"
echo ""

# Navigate to erp-backend directory
cd "$(dirname "$0")/erp-backend" || exit 1

# Export environment variables for Spring Boot
export DB_NAME
export DB_USERNAME
export DB_PASSWORD

# Run the application
mvn spring-boot:run

