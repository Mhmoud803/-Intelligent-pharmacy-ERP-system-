import urllib.request
import json
import psycopg2

DB_CONFIG = {
    "host": "localhost",
    "port": 5433,
    "dbname": "pharmacy_db",
    "user": "admin",
    "password": "supersecretpassword",
}

def get_products_and_supplier():
    conn = psycopg2.connect(**DB_CONFIG)
    cursor = conn.cursor()
    
    # Get a supplier
    cursor.execute("SELECT supplier_id FROM supplier LIMIT 1")
    supplier_id = str(cursor.fetchone()[0])
    
    # Get a controlled substance product
    cursor.execute("SELECT product_id, name FROM products WHERE controlled_substance = true LIMIT 1")
    controlled_row = cursor.fetchone()
    
    # Get a normal product (not controlled substance)
    cursor.execute("SELECT product_id, name FROM products WHERE COALESCE(controlled_substance, false) = false LIMIT 1")
    normal_row = cursor.fetchone()
    
    conn.close()
    
    controlled_prod = (str(controlled_row[0]), controlled_row[1]) if controlled_row else (None, None)
    normal_prod = (str(normal_row[0]), normal_row[1]) if normal_row else (None, None)
    
    return supplier_id, controlled_prod, normal_prod

def run_prediction(supplier_id, product_id, quantity, order_date):
    url = "http://127.0.0.1:8000/api/analytics/suppliers/predict-lead-time"
    payload = {
        "supplierId": supplier_id,
        "productId": product_id,
        "quantity": quantity,
        "orderDate": order_date
    }
    
    req = urllib.request.Request(url, method="POST")
    req.add_header('Content-Type', 'application/json')
    data = json.dumps(payload).encode('utf-8')
    
    try:
        with urllib.request.urlopen(req, data=data, timeout=10) as response:
            body = json.loads(response.read().decode('utf-8'))
            return body.get("predictedLeadTimeDays")
    except Exception as e:
        return f"ERROR: {e}"

if __name__ == "__main__":
    supplier_id, controlled_prod, normal_prod = get_products_and_supplier()
    
    print("=" * 80)
    print("SCENARIO-BASED LEAD TIME PREDICTION TESTING")
    print("=" * 80)
    print(f"Supplier ID: {supplier_id}")
    print(f"Controlled Product: {controlled_prod[1]} ({controlled_prod[0]})")
    print(f"Normal Product: {normal_prod[1]} ({normal_prod[0]})")
    print("-" * 80)
    
    # Define test cases:
    # 1. Base case: normal product, mid-week (Wednesday), regular month (Jan), small quantity
    # 2. Weekend effect: normal product, Friday, regular month (Jan), small quantity
    # 3. Controlled substance: controlled product, mid-week (Wednesday), regular month (Jan), small quantity
    # 4. Weekend + Controlled regulatory trap: controlled product, Friday, regular month (Jan), small quantity
    # 5. High quantity (Tila Truck effect): normal product, Wednesday, regular month (Jan), large quantity (e.g. 500)
    # 6. Ramadan seasonality: normal product, Wednesday, Ramadan month (April 2026), large quantity (e.g. 500)
    # 7. Extreme combination: controlled product, Friday, Ramadan month (April 2026), large quantity (500)

    scenarios = [
        {
            "id": 1,
            "desc": "Baseline Order (Normal Product, Mid-week, Low Qty)",
            "prod_id": normal_prod[0],
            "qty": 10,
            "date": "2026-01-14"  # Wednesday
        },
        {
            "id": 2,
            "desc": "Weekend Order (Normal Product, Friday, Low Qty)",
            "prod_id": normal_prod[0],
            "qty": 10,
            "date": "2026-01-16"  # Friday
        },
        {
            "id": 3,
            "desc": "Controlled Regulatory Order (Controlled Prod, Mid-week, Low Qty)",
            "prod_id": controlled_prod[0],
            "qty": 10,
            "date": "2026-01-14"  # Wednesday
        },
        {
            "id": 4,
            "desc": "Weekend Controlled Regulatory Trap (Controlled Prod, Friday, Low Qty)",
            "prod_id": controlled_prod[0],
            "qty": 10,
            "date": "2026-01-16"  # Friday (Expected EDA inspection closure delay)
        },
        {
            "id": 5,
            "desc": "Massive Quantity Order (Normal Product, Mid-week, High Qty)",
            "prod_id": normal_prod[0],
            "qty": 1000,
            "date": "2026-01-14"  # Wednesday (Expected Tila truck penalty)
        },
        {
            "id": 6,
            "desc": "Ramadan Seasonality Order (Normal Product, Mid-week, High Qty in April)",
            "prod_id": normal_prod[0],
            "qty": 1000,
            "date": "2026-04-08"  # Wednesday in Ramadan (Expected holiday delay)
        },
        {
            "id": 7,
            "desc": "Extreme Combined Constraints (Controlled Prod, Friday, Ramadan, High Qty)",
            "prod_id": controlled_prod[0],
            "qty": 1000,
            "date": "2026-04-10"  # Friday in Ramadan (Expected max combined penalty)
        }
    ]
    
    header = f"{'ID':<3} | {'Scenario Description':<40} | {'Qty':<5} | {'Date':<10} | {'Lead Time (Days)':<16}"
    print(header)
    print("-" * len(header))
    
    for s in scenarios:
        if not s["prod_id"]:
            print(f"{s['id']:<3} | {s['desc']:<40} | {s['qty']:<5} | {s['date']:<10} | {'N/A (No Product)'}")
            continue
            
        prediction = run_prediction(supplier_id, s["prod_id"], s["qty"], s["date"])
        print(f"{s['id']:<3} | {s['desc']:<40} | {s['qty']:<5} | {s['date']:<10} | {prediction:<16}")
    
    print("=" * 80)
