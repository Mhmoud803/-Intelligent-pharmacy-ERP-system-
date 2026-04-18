#!/usr/bin/env bash
# Install / build project dependencies for local development.
#
#   * Backend : mvn clean install -DskipTests
#   * Frontend: npm install
#
# Usage (from anywhere):
#   ./scripts/dev-tools/install-deps.sh
#
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT_DIR="$(cd "$SCRIPT_DIR/../.." && pwd)"

echo "=== Smart ERP System – Install dependencies ==="
echo "Repository root: $ROOT_DIR"
echo ""

echo "1) Building backend with Maven..."
cd "$ROOT_DIR/modules/backend/erp-backend"
mvn clean install -DskipTests

echo ""
echo "2) Installing frontend dependencies..."
cd "$ROOT_DIR/modules/frontend/erp-web"
npm install

echo ""
echo "Setup complete."
echo ""
echo "To run everything:"
echo "  $SCRIPT_DIR/start-dev-env.sh"
echo ""
echo "Or individually:"
echo "  $SCRIPT_DIR/run-backend.sh"
echo "  cd $ROOT_DIR/modules/frontend/erp-web && npm run dev"
