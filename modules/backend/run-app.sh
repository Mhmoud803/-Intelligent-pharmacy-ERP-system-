#!/bin/bash

# ERP Backend Application Runner
# This script helps you run the application with the correct database password

echo "=== ERP Backend Application Runner ==="
echo ""

# Check if DB_PASSWORD is already set
if [ -z "$DB_PASSWORD" ]; then
    echo "Database password not set in environment."
    echo ""
    read -sp "Enter your PostgreSQL password for user 'postgres': " DB_PASSWORD
    echo ""
    export DB_PASSWORD
fi

# Set other database variables if not already set
export DB_NAME=${DB_NAME:-pharmacy}
export DB_USERNAME=${DB_USERNAME:-postgres}

echo "Using database configuration:"
echo "  Database: $DB_NAME"
echo "  Username: $DB_USERNAME"
echo "  Password: [HIDDEN]"
echo ""

# Navigate to erp-backend directory
cd "$(dirname "$0")/erp-backend" || exit 1

# Run the application
echo "Starting Spring Boot application..."
mvn spring-boot:run



