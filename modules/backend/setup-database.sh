#!/bin/bash

echo "=== PostgreSQL Database Setup ==="
echo ""

# Function to reset PostgreSQL password
reset_postgres_password() {
    local new_password=$1
    echo "Resetting PostgreSQL password for user 'postgres'..."
    echo "You may need to enter your sudo password."
    
    sudo -u postgres psql <<EOF
ALTER USER postgres PASSWORD '$new_password';
\q
EOF
    
    if [ $? -eq 0 ]; then
        echo "✓ Password reset successfully!"
        return 0
    else
        echo "✗ Failed to reset password"
        return 1
    fi
}

# Function to test connection
test_connection() {
    local password=$1
    echo "Testing database connection..."
    PGPASSWORD="$password" psql -h localhost -U postgres -d postgres -c "SELECT 1;" > /dev/null 2>&1
    return $?
}

# Function to create database
create_database() {
    local password=$1
    echo "Checking if 'pharmacy' database exists..."
    
    PGPASSWORD="$password" psql -h localhost -U postgres -c "SELECT 1 FROM pg_database WHERE datname='pharmacy'" | grep -q 1
    
    if [ $? -ne 0 ]; then
        echo "Creating 'pharmacy' database..."
        PGPASSWORD="$password" psql -h localhost -U postgres <<EOF
CREATE DATABASE pharmacy;
\q
EOF
        if [ $? -eq 0 ]; then
            echo "✓ Database 'pharmacy' created successfully!"
        else
            echo "✗ Failed to create database"
            return 1
        fi
    else
        echo "✓ Database 'pharmacy' already exists"
    fi
    return 0
}

# Main flow
echo "This script will help you set up the database for the ERP application."
echo ""
read -p "Do you want to reset the PostgreSQL password? (y/n): " reset_pwd

if [ "$reset_pwd" = "y" ] || [ "$reset_pwd" = "Y" ]; then
    read -sp "Enter new password for 'postgres' user: " new_password
    echo ""
    read -sp "Confirm password: " confirm_password
    echo ""
    
    if [ "$new_password" != "$confirm_password" ]; then
        echo "✗ Passwords don't match!"
        exit 1
    fi
    
    if [ -z "$new_password" ]; then
        echo "✗ Password cannot be empty!"
        exit 1
    fi
    
    reset_postgres_password "$new_password"
    
    if [ $? -eq 0 ]; then
        test_connection "$new_password"
        if [ $? -eq 0 ]; then
            echo "✓ Connection test successful!"
            create_database "$new_password"
            
            echo ""
            echo "=== Setup Complete ==="
            echo "To run the application, use:"
            echo "  export DB_PASSWORD=\"$new_password\""
            echo "  cd erp-backend"
            echo "  mvn spring-boot:run"
            echo ""
            echo "Or use the run script:"
            echo "  DB_PASSWORD=\"$new_password\" ./run.sh"
        else
            echo "✗ Connection test failed!"
            exit 1
        fi
    fi
else
    echo ""
    echo "Enter your existing PostgreSQL password to test the connection:"
    read -sp "Password: " existing_password
    echo ""
    
    test_connection "$existing_password"
    if [ $? -eq 0 ]; then
        echo "✓ Connection test successful!"
        create_database "$existing_password"
        
        echo ""
        echo "=== Setup Complete ==="
        echo "To run the application, use:"
        echo "  export DB_PASSWORD=\"$existing_password\""
        echo "  cd erp-backend"
        echo "  mvn spring-boot:run"
    else
        echo "✗ Connection test failed! Password may be incorrect."
        echo "Try running this script again and choose to reset the password."
        exit 1
    fi
fi



