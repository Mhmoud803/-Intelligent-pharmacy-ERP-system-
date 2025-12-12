# 🚀 START HERE - Fix Database Password

## The Problem
Your PostgreSQL password is wrong. The error says: `FATAL: password authentication failed for user "postgres"`

## ✅ SOLUTION (Run This Command):

```bash
cd /home/mahmoud/git/-Intelligent-pharmacy-ERP-system-/modules/backend
./reset-db-password.sh
```

This script will:
1. Reset PostgreSQL password to `admin123`
2. Update `application.yml` automatically
3. Tell you how to start the app

**You'll need to enter your sudo password when prompted.**

---

## After Running the Script:

Start your application:

```bash
cd erp-backend
mvn spring-boot:run
```

The application will start on: **http://localhost:8080**

---

## Alternative: Manual Fix

If the script doesn't work, do this manually:

### Step 1: Reset PostgreSQL password
```bash
sudo -u postgres psql -c "ALTER USER postgres PASSWORD 'admin123';"
```

### Step 2: Update application.yml
Edit: `backend/erp-backend/src/main/resources/application.yml`

Find line 9 and change:
```yaml
password: ${DB_PASSWORD:admin123}
```

(It should already be set to `admin123` after running the script)

### Step 3: Start the application
```bash
cd erp-backend
mvn spring-boot:run
```

---

## Verify It Works

After starting, you should see:
```
Started ErpApplication in X.XXX seconds
```

If you still get password errors, make sure:
1. The password in `application.yml` matches what you set in PostgreSQL
2. You ran `./reset-db-password.sh` successfully
3. The `pharmacy` database exists (it will be created automatically if it doesn't)



