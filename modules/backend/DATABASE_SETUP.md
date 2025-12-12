# Database Setup Instructions

## Current Issue
The application requires a PostgreSQL database password to connect. The password is currently not configured.

## Option 1: Set Password as Environment Variable (Recommended)

### For a single session:
```bash
export DB_PASSWORD="your_postgres_password"
cd erp-backend
mvn spring-boot:run
```

### For permanent setup (add to ~/.bashrc or ~/.profile):
```bash
echo 'export DB_PASSWORD="your_postgres_password"' >> ~/.bashrc
source ~/.bashrc
```

## Option 2: Use the Provided Run Script

Simply run:
```bash
cd /home/mahmoud/git/-Intelligent-pharmacy-ERP-system-/modules/backend
./run-app.sh
```

The script will prompt you for the password.

## Option 3: Reset PostgreSQL Password

If you don't know your PostgreSQL password, you can reset it:

1. **Switch to postgres user and access psql:**
   ```bash
   sudo -u postgres psql
   ```

2. **In the PostgreSQL prompt, run:**
   ```sql
   ALTER USER postgres PASSWORD 'your_new_password';
   \q
   ```

3. **Then set it as an environment variable:**
   ```bash
   export DB_PASSWORD="your_new_password"
   ```

## Option 4: Create the Database (if it doesn't exist)

After setting the password, create the database if needed:

```bash
# Connect to PostgreSQL
psql -h localhost -U postgres

# Create the database
CREATE DATABASE pharmacy;

# Exit
\q
```

## Verify Your Setup

Test your database connection:
```bash
export DB_PASSWORD="your_password"
psql -h localhost -U postgres -d pharmacy -c "SELECT version();"
```

If this works, your application should also connect successfully.



