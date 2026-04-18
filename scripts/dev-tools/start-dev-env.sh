#!/usr/bin/env bash
# Start both backend (:8080) and frontend (:5173) for local development.
#
# Usage:
#   DB_PASSWORD=yourpass ./scripts/dev-tools/start-dev-env.sh
#
# Environment variables (all optional except DB_PASSWORD):
#   DB_HOST      default: localhost
#   DB_USERNAME  default: postgres
#   DB_NAME      default: pharmacy
#   DB_PASSWORD  required - no default
#   SPRING_PROFILES_ACTIVE  default: dev
#
# Backend log : /tmp/backend.log
# Frontend log: /tmp/frontend.log
#
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT_DIR="$(cd "$SCRIPT_DIR/../.." && pwd)"
BACKEND_DIR="$ROOT_DIR/modules/backend/erp-backend"
FRONTEND_DIR="$ROOT_DIR/modules/frontend/erp-web"

GREEN='\033[0;32m'
YELLOW='\033[1;33m'
RED='\033[0;31m'
NC='\033[0m'

DB_HOST="${DB_HOST:-localhost}"
DB_USERNAME="${DB_USERNAME:-postgres}"
DB_NAME="${DB_NAME:-pharmacy}"
export SPRING_PROFILES_ACTIVE="${SPRING_PROFILES_ACTIVE:-dev}"

if [[ -z "${DB_PASSWORD:-}" ]]; then
    echo -e "${RED}ERROR: DB_PASSWORD is not set.${NC}" >&2
    echo "       Export it before running this script:" >&2
    echo "         export DB_PASSWORD=yoursecret" >&2
    exit 1
fi

echo "=========================================="
echo "ERP Project Runner"
echo "=========================================="
echo ""

echo "Cleaning up existing processes..."
pkill -f "spring-boot:run" 2>/dev/null || true
pkill -f "vite" 2>/dev/null || true
sleep 2

echo "Database Configuration:"
echo "  Host:     $DB_HOST"
echo "  Database: $DB_NAME"
echo "  Username: $DB_USERNAME"
echo "  Profile:  $SPRING_PROFILES_ACTIVE"
echo ""

echo "Testing database connection..."
if PGPASSWORD="$DB_PASSWORD" psql -U "$DB_USERNAME" -h "$DB_HOST" -d "$DB_NAME" -c "SELECT 1;" > /dev/null 2>&1; then
    echo -e "${GREEN}Database connection successful.${NC}"
else
    echo -e "${RED}Database connection failed.${NC}"
    echo ""
    echo "Please ensure:"
    echo "  1. PostgreSQL is running"
    echo "  2. Database '$DB_NAME' exists  ( $SCRIPT_DIR/create-db.sh )"
    echo "  3. DB_PASSWORD is correct"
    read -rp "Continue anyway? (y/n) " -n 1 REPLY
    echo
    [[ $REPLY =~ ^[Yy]$ ]] || exit 1
fi

echo ""
echo "Starting services..."
echo ""

export DB_HOST DB_NAME DB_USERNAME DB_PASSWORD

echo -e "${YELLOW}Starting backend...${NC}"
cd "$BACKEND_DIR"
nohup mvn spring-boot:run > /tmp/backend.log 2>&1 &
BACKEND_PID=$!
echo "Backend PID:  $BACKEND_PID"
echo "Backend logs: /tmp/backend.log"

sleep 5

echo -e "${YELLOW}Starting frontend...${NC}"
cd "$FRONTEND_DIR"
nohup npm run dev > /tmp/frontend.log 2>&1 &
FRONTEND_PID=$!
echo "Frontend PID:  $FRONTEND_PID"
echo "Frontend logs: /tmp/frontend.log"

echo ""
echo -e "${GREEN}Services started.${NC}"
echo ""
echo "Waiting for services to be ready..."
sleep 15

BACKEND_UP=false
FRONTEND_UP=false

for _ in {1..30}; do
    if ss -tlnp 2>/dev/null | grep -q ":8080"; then
        BACKEND_UP=true
    fi
    if ss -tlnp 2>/dev/null | grep -q ":5173"; then
        FRONTEND_UP=true
    fi
    if [ "$BACKEND_UP" = true ] && [ "$FRONTEND_UP" = true ]; then
        break
    fi
    sleep 2
done

echo ""
echo "=========================================="
echo "Service Status"
echo "=========================================="

if [ "$BACKEND_UP" = true ]; then
    echo -e "${GREEN}Backend:  http://localhost:8080${NC}"
    echo "   API:      http://localhost:8080/api"
    echo "   Swagger:  http://localhost:8080/swagger-ui/index.html"
else
    echo -e "${RED}Backend: not listening on :8080${NC}"
    echo "   Check logs: tail -f /tmp/backend.log"
fi

if [ "$FRONTEND_UP" = true ]; then
    echo -e "${GREEN}Frontend: http://localhost:5173${NC}"
else
    echo -e "${RED}Frontend: not listening on :5173${NC}"
    echo "   Check logs: tail -f /tmp/frontend.log"
fi

echo ""
echo "To stop services:"
echo "  pkill -f 'spring-boot:run'"
echo "  pkill -f 'vite'"
echo ""
echo "To view logs:"
echo "  tail -f /tmp/backend.log"
echo "  tail -f /tmp/frontend.log"
echo ""

wait
