#!/usr/bin/env bash
# Create PostgreSQL database "pharmacy" for erp-backend.
# Usage: ./scripts/create-db.sh
# Or with password: PGPASSWORD=yourpass ./scripts/create-db.sh

set -e
export PGPASSWORD="${PGPASSWORD:-Mo17112003}"
psql -U postgres -h localhost -tc "SELECT 1 FROM pg_database WHERE datname = 'pharmacy'" | grep -q 1 || \
  psql -U postgres -h localhost -c "CREATE DATABASE pharmacy;"
echo "Database 'pharmacy' is ready."
