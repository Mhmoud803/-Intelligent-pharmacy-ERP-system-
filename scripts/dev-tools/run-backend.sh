#!/usr/bin/env bash
# Start the ERP backend (Spring Boot, dev profile) after verifying DB connectivity.
#
# Usage:
#   DB_PASSWORD=yourpass ./scripts/dev-tools/run-backend.sh
#
# Environment variables (all optional except DB_PASSWORD):
#   DB_HOST      default: localhost
#   DB_USERNAME  default: postgres
#   DB_NAME      default: pharmacy
#   DB_PASSWORD  required - no default
#   SPRING_PROFILES_ACTIVE  default: dev
#
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT_DIR="$(cd "$SCRIPT_DIR/../.." && pwd)"
BACKEND_DIR="$ROOT_DIR/modules/backend/erp-backend"

DB_HOST="${DB_HOST:-localhost}"
DB_USERNAME="${DB_USERNAME:-postgres}"
DB_NAME="${DB_NAME:-pharmacy}"
export SPRING_PROFILES_ACTIVE="${SPRING_PROFILES_ACTIVE:-dev}"

if [[ -z "${DB_PASSWORD:-}" ]]; then
    echo "ERROR: DB_PASSWORD is not set." >&2
    echo "       Export it before running this script:" >&2
    echo "         export DB_PASSWORD=yoursecret" >&2
    exit 1
fi

echo "=========================================="
echo "ERP Backend Runner"
echo "=========================================="
echo "Host:     $DB_HOST"
echo "Database: $DB_NAME"
echo "Username: $DB_USERNAME"
echo "Profile:  $SPRING_PROFILES_ACTIVE"
echo ""

echo "Testing database connection..."
if PGPASSWORD="$DB_PASSWORD" psql -U "$DB_USERNAME" -h "$DB_HOST" -d "$DB_NAME" -c "SELECT 1;" > /dev/null 2>&1; then
    echo "Database connection successful."
else
    echo "Database connection failed." >&2
    echo ""
    echo "Make sure:"
    echo "  1. PostgreSQL is running"
    echo "  2. Database '$DB_NAME' exists  ( ./scripts/dev-tools/create-db.sh )"
    echo "  3. DB_PASSWORD is correct"
    read -rp "Continue anyway? (y/n) " -n 1 REPLY
    echo
    [[ $REPLY =~ ^[Yy]$ ]] || exit 1
fi

echo ""
echo "Starting Spring Boot application..."

export DB_HOST DB_NAME DB_USERNAME DB_PASSWORD

cd "$BACKEND_DIR"
mvn spring-boot:run
