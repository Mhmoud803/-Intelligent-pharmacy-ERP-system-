#!/usr/bin/env python3
"""
seed_supplier_history.py
------------------------
Seeds the PostgreSQL database with 600+ completed Purchase Orders (POs) and
matching Goods Receipts over the last 180 days.

This is a physical database seeder writing directly to:
  1. purchase_order
  2. "PO_items"
  3. goods_receipt
  4. goods_receipt_line

It respects all constraints (Foreign Keys) by querying existing active records in:
  - supplier
  - products
  - warehouse
  - users

Generates distinct, high-fidelity lead time behaviors for ML training:
  - Supplier 101 (United Pharma): Very fast & reliable (lead time = 3 days, std=0.2).
  - Supplier 102 (Cairo Medicines): Delivery averages 5 days. Thursdays/Fridays jump to 8 days due to weekend logistical delays.
  - Supplier 105 (Delta Distribution): Lead time scales non-linearly with quantity ordered (3 days base + 1 day per 75 units).
  - Others: Normal distribution (mean=4 days, std=0.5).
"""

import sys
import os
import random
from datetime import datetime, timedelta
import psycopg2

# DB Connection details (Host connects to exposed port 5433)
DB_CONFIG = {
    "host": "localhost",
    "port": 5433,
    "dbname": "pharmacy_db",
    "user": "admin",
    "password": "supersecretpassword",
}

def main():
    print("── Starting Supplier History Database Seeder ──")
    try:
        conn = psycopg2.connect(**DB_CONFIG)
        cursor = conn.cursor()
    except Exception as e:
        print(f"❌ Connection failed: {e}")
        print("Make sure Docker containers are running and port 5433 is exposed.")
        sys.exit(1)

    try:
        # 1. Fetch valid master records
        print("🔍 Querying active suppliers, products, warehouses, and users...")
        
        cursor.execute("SELECT supplier_id FROM supplier WHERE UPPER(active_status::text) = 'ACTIVE';")
        suppliers = [r[0] for r in cursor.fetchall()]
        
        cursor.execute("SELECT product_id, COALESCE(controlled_substance, false) FROM products;")
        products = cursor.fetchall() # List of tuples (id, is_controlled)
        
        cursor.execute("SELECT id FROM warehouse LIMIT 1;")
        warehouse_row = cursor.fetchone()
        warehouse_id = warehouse_row[0] if warehouse_row else None
        
        cursor.execute("SELECT user_id FROM users LIMIT 1;")
        user_row = cursor.fetchone()
        user_id = user_row[0] if user_row else None

        # 2. Check if we need to seed master data
        if not suppliers:
            print("⚠️ No active suppliers found. Seeding default suppliers...")
            default_suppliers = [
                (101, "شركة الأدوية المتحدة", "ACTIVE"),
                (102, "مؤسسة الصحة الدوائية", "ACTIVE"),
                (103, "شركة النيل للأدوية", "ACTIVE"),
                (104, "المجموعة الطبية العربية", "ACTIVE"),
                (105, "فارماكير للتوزيع", "ACTIVE")
            ]
            cursor.executemany(
                "INSERT INTO supplier (supplier_id, supplier_name, active_status) VALUES (%s, %s, %s) ON CONFLICT (supplier_id) DO NOTHING;",
                default_suppliers
            )
            suppliers = [101, 102, 103, 104, 105]

        if not products:
            print("⚠️ No products found. Seeding default products...")
            default_products = [
                (1, "Amoxicillin 500mg", "Amoxicillin", 15, 20, False),
                (2, "Azithromycin 250mg", "Azithromycin", 30, 45, False),
                (3, "Ciprofloxacin 500mg", "Ciprofloxacin", 25, 35, False),
                (4, "Paracetamol 500mg", "Paracetamol", 5, 8, False),
                (5, "Morphine Sulfate 10mg", "Morphine", 100, 150, True),
                (6, "Insulin Glargine", "Insulin", 120, 180, True),
                (7, "Vitamin C 1000mg", "Ascorbic Acid", 10, 15, False),
                (8, "Omega 3 Fish Oil", "Omega 3", 20, 30, False),
                (9, "Diazepam 5mg", "Diazepam", 40, 60, True),
                (10, "Loratadine 10mg", "Loratadine", 12, 18, False),
                (11, "Metformin 500mg", "Metformin", 8, 12, False),
                (12, "Atorvastatin 20mg", "Atorvastatin", 22, 32, False),
                (13, "Omeprazole 20mg", "Omeprazole", 14, 21, False),
                (14, "Fentanyl Patch", "Fentanyl", 200, 300, True),
                (15, "Salbutamol Inhaler", "Salbutamol", 35, 50, False)
            ]
            cursor.executemany(
                "INSERT INTO products (product_id, name, scientific_name, cost, selling_price, controlled_substance) VALUES (%s, %s, %s, %s, %s, %s) ON CONFLICT (product_id) DO NOTHING;",
                default_products
            )
            products = [(p[0], p[5]) for p in default_products]

        if not warehouse_id:
            print("⚠️ No warehouse found. Seeding warehouse...")
            cursor.execute(
                "INSERT INTO warehouse (name, location, capacity) VALUES ('Main Warehouse', 'Cairo', 10000) RETURNING id;"
            )
            warehouse_id = cursor.fetchone()[0]

        if not user_id:
            print("⚠️ No user found. Seeding admin user...")
            cursor.execute(
                "INSERT INTO users (username, password, email, role_id) VALUES ('admin@company.com', 'password123', 'admin@company.com', 1) RETURNING user_id;"
            )
            user_id = cursor.fetchone()[0]

        print(f"📊 Ready to seed. Suppliers: {len(suppliers)}, Products: {len(products)}, Warehouse: {warehouse_id}, User: {user_id}")

        # 3. Generate 7000 Purchase Orders & Goods Receipts
        print("🌱 Generating 7000 completed Purchase Orders with physics-based simulated logistics...")
        random.seed(42)
        today = datetime.now().date()
        
        seeded_count = 0
        for i in range(7000):
            supplier_id = random.choice(suppliers)
            
            # 3.1 Order Complexity & Volume
            num_items = random.randint(1, min(15, len(products))) # 1 to 15 distinct products
            selected_products = random.sample(products, num_items)
            
            total_qty = 0
            has_special_handling = False
            po_items_data = []
            
            for prod in selected_products:
                prod_id, is_controlled = prod
                qty = random.randint(10, 200)
                total_qty += qty
                if is_controlled:
                    has_special_handling = True
                # unit_price = 10.0 for simplicity in dummy data
                po_items_data.append((prod_id, 10.0, qty))
            
            total_amount = total_qty * 10.0
            
            # Select order date distributed over past 180 days
            days_ago = random.randint(1, 180)
            order_date = today - timedelta(days=days_ago)
            weekday = order_date.weekday()
            
            # 3.2 ADVANCED NON-LINEAR Physics-Based Lead Time Simulation
            base_lt = 3.0
            
            # Non-linear Complexity:
            if num_items <= 2:
                complexity_penalty = 0.0
            elif num_items <= 10:
                complexity_penalty = 0.8
            else:
                complexity_penalty = 2.5
            
            # Non-linear Volume Thresholds (Egyptian Truck Capacity)
            # Fits in a standard van (<150), medium "Jambo" truck (150-500), large freight "Tila" (>500)
            if total_qty < 150:
                volume_penalty = 0.0
            elif total_qty <= 500:
                volume_penalty = 1.0
            else:
                volume_penalty = 2.5
                
            # Complex Interaction 1: Egyptian Weekends + EDA Regulatory Constraints
            # If a controlled substance hits the weekend, EDA inspectors are off. Massive delay.
            if has_special_handling and weekday in [3, 4]:
                special_handling_penalty = 7.0  # Stuck in regulatory quarantine over weekend
            elif has_special_handling:
                special_handling_penalty = 2.5  # Normal weekday inspection
            elif weekday in [3, 4]:
                special_handling_penalty = 1.5  # Normal weekend delay
            else:
                special_handling_penalty = 0.0
                
            # Complex Interaction 2: Egyptian Seasonality (Ramadan & Summer Heat)
            month = order_date.month
            if month in [3, 4] and total_qty > 200:
                seasonality_penalty = 2.5  # Ramadan/Eid backlog (reduced working hours)
            elif month in [7, 8] and has_special_handling:
                seasonality_penalty = 1.5  # Summer Heat peak demand for refrigerated trucks
            else:
                seasonality_penalty = 0.0
            
            # Normal distribution noise for traffic/weather (-0.5 to +1.5 days variance)
            noise = random.normalvariate(0.5, 0.8)
            
            lead_time = base_lt + complexity_penalty + volume_penalty + special_handling_penalty + seasonality_penalty + noise
            lead_time = max(1, int(round(lead_time)))  # Physically must be at least 1 day
            
            receipt_date = order_date + timedelta(days=lead_time)
            
            # Insert Purchase Order
            po_number = f"PO-{order_date.strftime('%Y%m%d')}-{i+1:04d}"
            cursor.execute(
                """
                INSERT INTO purchase_order (po_number, order_date, expected_date, supplier_id, requested_by, status, total_amount)
                VALUES (%s, %s, %s, %s, %s, 'CLOSED'::generic_status_t, %s) RETURNING po_id;
                """,
                (po_number, order_date, order_date + timedelta(days=7), supplier_id, user_id, total_amount)
            )
            po_id = cursor.fetchone()[0]
            
            # Insert PO Items & Goods Receipt Lines
            cursor.execute(
                """
                INSERT INTO goods_receipt (po_id, supplier_id, warehouse_id, created_by_user_id, status, received_at)
                VALUES (%s, %s, %s, %s, 'RELEASED', %s) RETURNING id;
                """,
                (po_id, supplier_id, warehouse_id, user_id, receipt_date)
            )
            gr_id = cursor.fetchone()[0]
            
            for item in po_items_data:
                prod_id, price, qty = item
                cursor.execute(
                    """
                    INSERT INTO po_items (po_id, prod_id, unit_price, qty_orderd, discount)
                    VALUES (%s, %s, %s, %s, 0.0);
                    """,
                    (po_id, prod_id, price, qty)
                )
                
                cursor.execute(
                    """
                    INSERT INTO goods_receipt_line (goods_receipt_id, product_id, batch_number, expiry_date, ordered_quantity, qty_received)
                    VALUES (%s, %s, %s, %s, %s, %s);
                    """,
                    (gr_id, prod_id, f"LOT-{gr_id:05d}-{str(prod_id)[:8]}", receipt_date + timedelta(days=365), qty, qty)
                )
            
            seeded_count += 1
            if seeded_count % 100 == 0:
                print(f"  • Progress: {seeded_count}/600 POs inserted...")
                
        conn.commit()
        print(f"🎉 Successfully seeded {seeded_count} completed Purchase Orders and Goods Receipts in PostgreSQL!")
        
        # Verify aggregate view is alive
        cursor.execute("SELECT COUNT(*) FROM ai_supplier_order_log;")
        view_rows = cursor.fetchone()[0]
        print(f"📈 Total aggregated rows visible in 'ai_supplier_order_log' View: {view_rows}")
        
    except Exception as e:
        conn.rollback()
        print(f"❌ Transaction rolled back due to error: {e}")
        sys.exit(1)
    finally:
        cursor.close()
        conn.close()

if __name__ == "__main__":
    main()