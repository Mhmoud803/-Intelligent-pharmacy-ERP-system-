#!/bin/bash

# Database Setup Script
echo "=========================================="
echo "Database Setup Script"
echo "=========================================="
echo ""

DB_NAME=${DB_NAME:-pharmacy}
DB_USERNAME=${DB_USERNAME:-postgres}

echo "This script will:"
echo "  1. Check if PostgreSQL is running"
echo "  2. Create database '$DB_NAME' if it doesn't exist"
echo "  3. Run the database schema from database.sql"
echo ""

# Check PostgreSQL status
if ! sudo systemctl is-active --quiet postgresql; then
    echo "⚠️  PostgreSQL is not running. Starting it..."
    sudo systemctl start postgresql
    sleep 2
fi

# Check if database exists
if sudo -u postgres psql -lqt | cut -d \| -f 1 | grep -qw "$DB_NAME"; then
    echo "✅ Database '$DB_NAME' already exists."
    read -p "Do you want to recreate it? (y/n) " -n 1 -r
    echo
    if [[ $REPLY =~ ^[Yy]$ ]]; then
        echo "Dropping database..."
        sudo -u postgres psql -c "DROP DATABASE IF EXISTS $DB_NAME;"
        echo "Creating database..."
        sudo -u postgres psql -c "CREATE DATABASE $DB_NAME;"
    fi
else
    echo "Creating database '$DB_NAME'..."
    sudo -u postgres psql -c "CREATE DATABASE $DB_NAME;"
    if [ $? -eq 0 ]; then
        echo "✅ Database created successfully!"
    else
        echo "❌ Failed to create database."
        exit 1
    fi
fi

# Check if database.sql exists
DB_SQL="../database.sql"
if [ -f "$DB_SQL" ]; then
    echo ""
    read -p "Do you want to run database.sql to create tables? (y/n) " -n 1 -r
    echo
    if [[ $REPLY =~ ^[Yy]$ ]]; then
        echo "Running database.sql..."
        sudo -u postgres psql -d "$DB_NAME" -f "$DB_SQL" 2>&1 | tail -20
        echo ""
        echo "✅ Database schema loaded!"
    fi
else
    echo "⚠️  database.sql not found at $DB_SQL"
fi

echo ""
echo "✅ Database setup complete!"
echo ""
echo "To set the password, run:"
echo "  sudo -u postgres psql -c \"ALTER USER postgres PASSWORD 'your_password';\""
echo ""
echo "Then set it in your environment:"
echo "  export DB_PASSWORD=your_password"

