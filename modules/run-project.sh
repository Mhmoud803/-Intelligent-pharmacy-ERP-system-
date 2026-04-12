#!/bin/bash

# ERP Project Runner - Runs both backend and frontend
echo "=========================================="
echo "ERP Project Runner"
echo "=========================================="
echo ""

# Colors
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
RED='\033[0;31m'
NC='\033[0m' # No Color

# Kill any existing processes
echo "Cleaning up existing processes..."
pkill -f "spring-boot:run" 2>/dev/null
pkill -f "vite" 2>/dev/null
sleep 2

# Database configuration
DB_NAME=${DB_NAME:-pharmacy}
DB_USERNAME=${DB_USERNAME:-postgres}
DB_PASSWORD=${DB_PASSWORD:-Mo17112003}

echo "Database Configuration:"
echo "  Database: $DB_NAME"
echo "  Username: $DB_USERNAME"
echo "  Password: [HIDDEN]"
echo ""

# Test database connection
echo "Testing database connection..."
if PGPASSWORD="$DB_PASSWORD" psql -U "$DB_USERNAME" -h localhost -d "$DB_NAME" -c "SELECT 1;" > /dev/null 2>&1; then
    echo -e "${GREEN}✅ Database connection successful!${NC}"
else
    echo -e "${RED}❌ Database connection failed!${NC}"
    echo ""
    echo "Please ensure:"
    echo "  1. PostgreSQL is running"
    echo "  2. Database '$DB_NAME' exists"
    echo "  3. Password is correct"
    echo ""
    echo "To set password: export DB_PASSWORD=your_password"
    echo "To create database: cd backend && ./setup-database.sh"
    echo ""
    read -p "Continue anyway? (y/n) " -n 1 -r
    echo
    if [[ ! $REPLY =~ ^[Yy]$ ]]; then
        exit 1
    fi
fi

echo ""
echo "Starting services..."
echo ""

# Start backend
echo -e "${YELLOW}Starting backend...${NC}"
cd "$(dirname "$0")/backend/erp-backend" || exit 1
export DB_NAME DB_USERNAME DB_PASSWORD
nohup mvn spring-boot:run > /tmp/backend.log 2>&1 &
BACKEND_PID=$!
echo "Backend PID: $BACKEND_PID"
echo "Backend logs: /tmp/backend.log"

# Wait a bit for backend to start
sleep 5

# Start frontend
echo -e "${YELLOW}Starting frontend...${NC}"
cd "$(dirname "$0")/frontend/erp-web" || exit 1
nohup npm run dev > /tmp/frontend.log 2>&1 &
FRONTEND_PID=$!
echo "Frontend PID: $FRONTEND_PID"
echo "Frontend logs: /tmp/frontend.log"

echo ""
echo -e "${GREEN}✅ Services started!${NC}"
echo ""
echo "Waiting for services to be ready..."
sleep 15

# Check if services are running
BACKEND_UP=false
FRONTEND_UP=false

for i in {1..30}; do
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
    echo -e "${GREEN}✅ Backend: http://localhost:8080${NC}"
    echo "   API: http://localhost:8080/api"
else
    echo -e "${RED}❌ Backend: Not running${NC}"
    echo "   Check logs: tail -f /tmp/backend.log"
fi

if [ "$FRONTEND_UP" = true ]; then
    echo -e "${GREEN}✅ Frontend: http://localhost:5173${NC}"
else
    echo -e "${RED}❌ Frontend: Not running${NC}"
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

# Keep script running
wait

