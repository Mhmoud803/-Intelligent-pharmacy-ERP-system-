# Database Foreign Key Constraint Fix Guide

## Problem
Hibernate fails with foreign key constraint violation:
```
rfq_items.rfq_id references request_for_quotaion.RFQ_id but parent row does not exist
```

## Root Cause
1. **Table Creation Order**: In `schema.sql`, `RFQ_items` table is created (line 281) **before** `Request_for_quotaion` table (line 359)
2. **Missing Foreign Key Constraints**: The schema doesn't explicitly define foreign key constraints
3. **Hibernate Auto-Update Conflicts**: When `ddl-auto=update` is used, Hibernate tries to enforce relationships but tables may exist in wrong order

## Solution

### Option 1: Use Hibernate Auto-Update (Recommended for Development)

1. **Ensure database is clean**:
   ```bash
   ./reset-database.sh
   ```

2. **Start the application** - Hibernate will create tables in the correct order based on entity relationships:
   - `Request_for_quotaion` will be created first (parent)
   - `RFQ_items` will be created second (child with foreign key)

3. **DataInitializer will populate** sample data in the correct order:
   - Suppliers first
   - RFQs second
   - RFQ Items third (after RFQs exist)

### Option 2: Use Fixed Schema SQL

1. **Reset the database**:
   ```bash
   ./reset-database.sh
   ```

2. **Apply the fixed schema**:
   ```bash
   psql -h localhost -U mahmoud -d pharmacy_erp -f fix-rfq-schema.sql
   ```

3. **Update application.properties**:
   ```properties
   spring.jpa.hibernate.ddl-auto=validate  # or 'none'
   ```

4. **Start the application** - it will use existing schema

### Option 3: Manual Fix

1. **Drop tables in reverse dependency order**:
   ```sql
   DROP TABLE IF EXISTS RFQ_items CASCADE;
   DROP TABLE IF EXISTS Request_for_quotaion CASCADE;
   ```

2. **Recreate in correct order** (see `fix-rfq-schema.sql`):
   ```sql
   -- Create parent table first
   CREATE TABLE Request_for_quotaion (...);
   
   -- Create child table second with foreign key
   CREATE TABLE RFQ_items (
     ...
     CONSTRAINT fk_rfq_item_rfq FOREIGN KEY (RFQ_id) 
       REFERENCES Request_for_quotaion(RFQ_id) 
       ON DELETE CASCADE
   );
   ```

## Configuration

### application.properties Settings

**For Hibernate-managed schema (ddl-auto=update)**:
```properties
spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true
```
- ✅ Hibernate creates tables in correct order
- ✅ Automatically handles relationships
- ⚠️ Requires clean database on first run

**For Schema SQL management (ddl-auto=none/validate)**:
```properties
spring.jpa.hibernate.ddl-auto=validate
spring.jpa.show-sql=true
```
- ✅ Full control over schema
- ✅ Use `fix-rfq-schema.sql` for correct structure
- ⚠️ Must manually manage schema changes

## Verification

After applying the fix, verify:

1. **Check table creation order**:
   ```sql
   SELECT table_name 
   FROM information_schema.tables 
   WHERE table_schema = 'public' 
   AND table_name IN ('request_for_quotaion', 'rfq_items')
   ORDER BY table_name;
   ```

2. **Check foreign key constraint**:
   ```sql
   SELECT 
     tc.constraint_name, 
     tc.table_name, 
     kcu.column_name,
     ccu.table_name AS foreign_table_name,
     ccu.column_name AS foreign_column_name 
   FROM information_schema.table_constraints AS tc 
   JOIN information_schema.key_column_usage AS kcu
     ON tc.constraint_name = kcu.constraint_name
   JOIN information_schema.constraint_column_usage AS ccu
     ON ccu.constraint_name = tc.constraint_name
   WHERE tc.constraint_type = 'FOREIGN KEY' 
   AND tc.table_name = 'rfq_items';
   ```

3. **Test data insertion**:
   - Start the application
   - Check logs for "Sample data initialized successfully!"
   - Verify no foreign key errors

## Files Created

- `reset-database.sh` - Script to clean database
- `fix-rfq-schema.sql` - Fixed schema with correct table order and foreign keys
- `DATABASE_FIX_GUIDE.md` - This guide

## Notes

- The `DataInitializer` class already creates data in the correct order (RFQs before RFQ Items)
- The issue occurs when tables are created from `schema.sql` in wrong order
- Always ensure parent tables exist before child tables with foreign keys
- Use CASCADE on foreign keys to allow proper cleanup

