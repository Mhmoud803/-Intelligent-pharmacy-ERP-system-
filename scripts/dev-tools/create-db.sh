#!/usr/bin/env bash
# Create the PostgreSQL database used by erp-backend if it does not already exist.
#
# Usage:
#   DB_PASSWORD=yourpass ./scripts/dev-tools/create-db.sh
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

export PGPASSWORD="$DB_PASSWORD"

if psql -U "$DB_USERNAME" -h "$DB_HOST" -tc "SELECT 1 FROM pg_database WHERE datname = '$DB_NAME'" | grep -q 1; then
    echo "Database '$DB_NAME' already exists on $DB_HOST."
else
    psql -U "$DB_USERNAME" -h "$DB_HOST" -c "CREATE DATABASE $DB_NAME;"
    echo "Database '$DB_NAME' created on $DB_HOST."
fi
