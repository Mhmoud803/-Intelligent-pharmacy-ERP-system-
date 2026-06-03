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

def get_valid_ids():
    conn = psycopg2.connect(**DB_CONFIG)
    cursor = conn.cursor()
    # Get a real supplier
    cursor.execute("SELECT supplier_id FROM supplier LIMIT 1")
    supplier_id = cursor.fetchone()[0]
    
    # Get a real product (preferably controlled substance to trigger complex logic)
    cursor.execute("SELECT product_id FROM products WHERE controlled_substance = true LIMIT 1")
    row = cursor.fetchone()
    if not row:
        cursor.execute("SELECT product_id FROM products LIMIT 1")
        row = cursor.fetchone()
    product_id = row[0]
    
    conn.close()
    return str(supplier_id), str(product_id)

if __name__ == "__main__":
    try:
        sup_id, prod_id = get_valid_ids()
        print(f"Fetched Valid IDs from DB - Supplier: {sup_id}, Product: {prod_id}")
        
        url = "http://127.0.0.1:8000/api/analytics/suppliers/predict-lead-time"
        payload = {
            "supplierId": sup_id,
            "productId": prod_id,
            "quantity": 300, # Large enough to trigger Tila/Ramadan logic
            "orderDate": "2026-04-10" # A Friday in April to trigger Ramadan and Weekend logic
        }
        
        print("\nSending Real Prediction Request...")
        req = urllib.request.Request(url, method="POST")
        req.add_header('Content-Type', 'application/json')
        data = json.dumps(payload).encode('utf-8')
        
        with urllib.request.urlopen(req, data=data, timeout=5) as response:
            status = response.status
            body = json.loads(response.read().decode('utf-8'))
            print(f"Status Code: {status}")
            print(f"Response: {json.dumps(body, indent=2)}")
            
            if not body.get("isColdStart"):
                print("\nSUCCESS! XGBoost Model processed the 14 features and generated a valid prediction!")
            else:
                print("\nWARNING: Still hitting Cold Start fallback.")
    except Exception as e:
        print(f"Verification Failed: {e}")
