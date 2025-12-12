#!/bin/bash
echo "=== Quick Fix: Reset PostgreSQL Password ==="
echo ""
echo "This will reset your PostgreSQL password to 'admin123'"
echo "You'll need to enter your sudo password."
echo ""
read -p "Press Enter to continue or Ctrl+C to cancel..."
sudo -u postgres psql -c "ALTER USER postgres PASSWORD 'admin123';"
if [ $? -eq 0 ]; then
    echo ""
    echo "✓ Password reset to 'admin123'"
    echo "Updating application.yml..."
    cd erp-backend/src/main/resources
    sed -i "s/password: \${DB_PASSWORD:.*}/password: admin123/" application.yml
    echo "✓ application.yml updated"
    echo ""
    echo "Starting application..."
    cd ../../..
    mvn spring-boot:run
else
    echo "✗ Failed to reset password"
    exit 1
fi
