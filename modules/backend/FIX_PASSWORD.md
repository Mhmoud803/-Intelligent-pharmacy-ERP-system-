# FIX YOUR DATABASE PASSWORD - QUICK FIX

## The Problem
Your PostgreSQL password is wrong. You need to either:
1. Find your current password, OR
2. Reset it to a new one

## Solution 1: Reset Password (Recommended)

Run this ONE command (you'll need to enter your sudo password):

```bash
sudo -u postgres psql -c "ALTER USER postgres PASSWORD 'newpassword123';"
```

Then update `application.yml` with your new password:

```bash
cd /home/mahmoud/git/-Intelligent-pharmacy-ERP-system-/modules/backend/erp-backend/src/main/resources
```

Edit `application.yml` and change line 7 to:
```yaml
password: newpassword123
```

Then run:
```bash
cd /home/mahmoud/git/-Intelligent-pharmacy-ERP-system-/modules/backend/erp-backend
mvn spring-boot:run
```

## Solution 2: Edit application.yml Directly

If you KNOW your password, just edit the file:

1. Open: `backend/erp-backend/src/main/resources/application.yml`
2. Change line 7: `password: ${DB_PASSWORD:postgres}` 
3. To: `password: YOUR_ACTUAL_PASSWORD`
4. Save and run: `mvn spring-boot:run`

## Solution 3: Use Environment Variable

If you want to keep password out of the file:

```bash
export DB_PASSWORD="your_actual_password"
cd erp-backend
mvn spring-boot:run
```

---

**The quickest fix is Solution 1 - just reset the password to something you know!**



