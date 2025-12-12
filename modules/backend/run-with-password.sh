#!/bin/bash

# Simple script to run the application with a password
# Usage: ./run-with-password.sh [password]

PASSWORD="${1:-postgres}"

echo "Starting ERP Backend with password: [hidden]"
echo "Database: pharmacy, User: postgres"
echo ""
echo "If this fails, try: ./run-with-password.sh your_actual_password"
echo ""

export DB_PASSWORD="$PASSWORD"
export DB_NAME="pharmacy"
export DB_USERNAME="postgres"

cd "$(dirname "$0")/erp-backend" || exit 1
mvn spring-boot:run



