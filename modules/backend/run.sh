#!/bin/bash
# Simple runner that exports DB_PASSWORD and runs the app

# Try the original password first, or prompt for it
if [ -z "$DB_PASSWORD" ]; then
    # Try common passwords or the original one
    export DB_PASSWORD="${1:-Mo17112003}"
fi

export DB_NAME=${DB_NAME:-pharmacy}
export DB_USERNAME=${DB_USERNAME:-postgres}

echo "Starting application with database: $DB_NAME, user: $DB_USERNAME"
cd "$(dirname "$0")/erp-backend"
mvn spring-boot:run



