# Quick Fix for Foreign Key Constraint Error

## The Error
```
rfq_items.rfq_id references request_for_quotaion.RFQ_id but parent row does not exist
```

## Quick Solution (Choose One)

### ✅ Option A: Reset Database and Let Hibernate Create Tables (Easiest)

```bash
# 1. Reset database
cd "Purchases Module"
./reset-database.sh

# 2. Start application
# Hibernate will create tables in correct order automatically
# DataInitializer will populate sample data
```

### ✅ Option B: Apply Fixed Schema SQL

```bash
# 1. Reset database
./reset-database.sh

# 2. Apply fixed schema
psql -h localhost -U mahmoud -d pharmacy_erp -f fix-rfq-schema.sql

# 3. Update application.properties
# Change: spring.jpa.hibernate.ddl-auto=validate

# 4. Start application
```

## Why This Happens

- `RFQ_items` table references `Request_for_quotaion` table
- In `schema.sql`, `RFQ_items` is created **before** `Request_for_quotaion` (wrong order!)
- Hibernate tries to enforce foreign key but parent table doesn't exist yet

## Files Created

- `reset-database.sh` - Clean database script
- `fix-rfq-schema.sql` - Corrected schema with proper table order
- `DATABASE_FIX_GUIDE.md` - Detailed guide
- `QUICK_FIX.md` - This file

## Verification

After fix, check logs for:
```
✅ Sample data initialized successfully!
   - Suppliers: 5
   - RFQs: 5
   - RFQ Items: 8
   - Purchase Orders: 2
```

No foreign key errors should appear.

