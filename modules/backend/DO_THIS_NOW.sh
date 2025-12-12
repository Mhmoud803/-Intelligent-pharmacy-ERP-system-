#!/bin/bash
echo "=========================================="
echo "FIXING DATABASE PASSWORD - RUNNING NOW"
echo "=========================================="
echo ""
echo "Step 1: Resetting PostgreSQL password to 'admin123'..."
sudo -u postgres psql -c "ALTER USER postgres PASSWORD 'admin123';" 2>&1
if [ $? -eq 0 ]; then
    echo "✓ Password reset successful!"
else
    echo "✗ Failed! You may need to enter sudo password"
    exit 1
fi

echo ""
echo "Step 2: Updating application.yml..."
sed -i "s/password: \${DB_PASSWORD:.*}/password: admin123/" erp-backend/src/main/resources/application.yml
if [ $? -eq 0 ]; then
    echo "✓ application.yml updated!"
else
    echo "✗ Failed to update application.yml"
    exit 1
fi

echo ""
echo "Step 3: Creating pharmacy database if needed..."
PGPASSWORD=admin123 psql -h localhost -U postgres -c "CREATE DATABASE pharmacy;" 2>&1 | grep -v "already exists" || echo "✓ Database ready"

echo ""
echo "=========================================="
echo "✓✓✓ SETUP COMPLETE! ✓✓✓"
echo "=========================================="
echo ""
echo "Now start your application:"
echo "  cd erp-backend"
echo "  mvn spring-boot:run"
echo ""
