#!/bin/bash

# Script to reset PostgreSQL password and update application.yml

PASSWORD="admin123"

echo "=========================================="
echo "Resetting PostgreSQL Password"
echo "=========================================="
echo ""
echo "This will reset the PostgreSQL 'postgres' user password to: $PASSWORD"
echo "You will need to enter your sudo password."
echo ""

# Reset PostgreSQL password
sudo -u postgres psql -c "ALTER USER postgres PASSWORD '$PASSWORD';"

if [ $? -eq 0 ]; then
    echo ""
    echo "✓ PostgreSQL password reset successfully!"
    
    # Update application.yml
    echo "Updating application.yml..."
    cd erp-backend/src/main/resources
    sed -i "s/password: \${DB_PASSWORD:.*}/password: $PASSWORD/" application.yml
    
    if [ $? -eq 0 ]; then
        echo "✓ application.yml updated successfully!"
        echo ""
        echo "=========================================="
        echo "Setup Complete!"
        echo "=========================================="
        echo ""
        echo "Now you can run the application:"
        echo "  cd ../../.."
        echo "  cd erp-backend"
        echo "  mvn spring-boot:run"
        echo ""
        echo "Or use this command:"
        echo "  cd ../.. && cd erp-backend && mvn spring-boot:run"
    else
        echo "✗ Failed to update application.yml"
        echo "Please manually update: erp-backend/src/main/resources/application.yml"
        echo "Set password to: $PASSWORD"
    fi
else
    echo ""
    echo "✗ Failed to reset PostgreSQL password"
    echo "Please run manually:"
    echo "  sudo -u postgres psql -c \"ALTER USER postgres PASSWORD '$PASSWORD';\""
    exit 1
fi



