#!/usr/bin/env bash
set -e

echo "=== Smart ERP System – Setup (Backend + Frontend) ==="

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

echo ""
echo "1) Building backend with Maven..."
cd "$ROOT_DIR/modules/backend/erp-backend"
mvn clean install -DskipTests

echo ""
echo "2) Installing frontend dependencies..."
cd "$ROOT_DIR/modules/frontend/erp-web"
npm install

echo ""
echo "✅ Setup complete."
echo ""
echo "To run the backend:"
echo "  cd modules/backend/erp-backend"
echo "  mvn spring-boot:run"
echo ""
echo "To run the frontend:"
echo "  cd modules/frontend/erp-web"
echo "  npm run dev"
echo ""

