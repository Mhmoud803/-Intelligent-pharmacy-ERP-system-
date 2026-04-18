#!/usr/bin/env bash
# Verify connectivity to the pharmacy PostgreSQL database and list tables.
#
# Usage:
#   DB_PASSWORD=yourpass ./scripts/dev-tools/check-database.sh
#
# Environment variables (all optional except DB_PASSWORD):
#   DB_HOST      default: localhost
#   DB_USERNAME  default: postgres
#   DB_NAME      default: pharmacy
#   DB_PASSWORD  required - no default
#
set -euo pipefail

DB_HOST="${DB_HOST:-localhost}"
DB_USERNAME="${DB_USERNAME:-postgres}"
DB_NAME="${DB_NAME:-pharmacy}"

if [[ -z "${DB_PASSWORD:-}" ]]; then
    echo "ERROR: DB_PASSWORD is not set." >&2
    echo "       Export it before running this script:" >&2
    echo "         export DB_PASSWORD=yoursecret" >&2
    exit 1
fi

echo "=========================================="
echo "Database Connection Checker"
echo "=========================================="
echo "Host:     $DB_HOST"
echo "Database: $DB_NAME"
echo "Username: $DB_USERNAME"
echo ""

export PGPASSWORD="$DB_PASSWORD"

if psql -U "$DB_USERNAME" -h "$DB_HOST" -d "$DB_NAME" -c "SELECT version();" 2>&1; then
    echo ""
    echo "Connection successful."
    echo ""
    echo "Listing tables:"
    psql -U "$DB_USERNAME" -h "$DB_HOST" -d "$DB_NAME" -c "\dt" 2>&1 | head -30
else
    echo ""
    echo "Connection failed." >&2
    echo ""
    echo "Troubleshooting:"
    echo "  1. Is PostgreSQL running?           sudo systemctl status postgresql"
    echo "  2. Does the database exist?         ./scripts/dev-tools/create-db.sh"
    echo "  3. Is the password correct?         export DB_PASSWORD=..."
    echo "  4. Is the user allowed from $DB_HOST?"
    exit 1
fi
