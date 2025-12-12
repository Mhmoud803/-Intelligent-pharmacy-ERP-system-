# Quick Start Guide

## The Problem
Your PostgreSQL password is not configured correctly. The application cannot connect to the database.

## Quick Solution (Choose One)

### Option 1: Automatic Setup (Recommended)
Run the setup script which will help you reset or configure your PostgreSQL password:

```bash
cd /home/mahmoud/git/-Intelligent-pharmacy-ERP-system-/modules/backend
./setup-database.sh
```

This script will:
- Help you reset the PostgreSQL password (if needed)
- Test the connection
- Create the 'pharmacy' database (if it doesn't exist)
- Show you how to run the application

### Option 2: Manual Setup

#### Step 1: Reset PostgreSQL Password
```bash
sudo -u postgres psql
```
Then in PostgreSQL:
```sql
ALTER USER postgres PASSWORD 'your_new_password';
\q
```

#### Step 2: Create Database (if needed)
```bash
psql -h localhost -U postgres
```
Then:
```sql
CREATE DATABASE pharmacy;
\q
```

#### Step 3: Run the Application
```bash
export DB_PASSWORD="your_new_password"
cd erp-backend
mvn spring-boot:run
```

### Option 3: Use the Run Script
```bash
cd /home/mahmoud/git/-Intelligent-pharmacy-ERP-system-/modules/backend
DB_PASSWORD="your_password" ./run.sh
```

## What Was Fixed

1. ✅ Fixed the `shared` module build issue (skip spring-boot plugin)
2. ✅ Updated `application.yml` to use environment variables
3. ✅ Created helper scripts for database setup and running

## Current Status

- ✅ Build: Working (both modules build successfully)
- ❌ Database: Password authentication failing
- ⚠️ Action Required: Set correct PostgreSQL password

Once you set the correct password, the application will start successfully!



