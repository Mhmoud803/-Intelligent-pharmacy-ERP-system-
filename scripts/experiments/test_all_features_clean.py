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

def check(name, url, method="GET", payload=None):
    print(f"=== Testing {name} ===")
    try:
        req = urllib.request.Request(url, method=method)
        if payload:
            req.add_header('Content-Type', 'application/json')
            data = json.dumps(payload).encode('utf-8')
        else:
            data = None
            
        with urllib.request.urlopen(req, data=data, timeout=30) as response:
            status = response.status
            body = json.loads(response.read().decode('utf-8'))
            print(f"Status: {status} OK")
            if "status" in body:
                print(f"Response Status: {body.get('status')}")
            else:
                print("Response parsed successfully.")
    except Exception as e:
        print(f"ERROR: {e}")

if __name__ == "__main__":
    conn = psycopg2.connect(**DB_CONFIG)
    cursor = conn.cursor()
    cursor.execute("SELECT supplier_id FROM supplier LIMIT 1")
    sup_id = str(cursor.fetchone()[0])
    cursor.execute("SELECT product_id FROM products LIMIT 1")
    prod_id = str(cursor.fetchone()[0])
    conn.close()

    check("Supplier Analytics (TOPSIS)", "http://127.0.0.1:8000/api/analytics/suppliers")
    
    check(
        "Lead Time Prediction (XGBoost)", 
        "http://127.0.0.1:8000/api/analytics/suppliers/predict-lead-time",
        method="POST",
        payload={
            "supplierId": sup_id,
            "productId": prod_id,
            "quantity": 100,
            "orderDate": "2026-06-15"
        }
    )

    check(
        "Supplier Recommendations (PuLP/MIP)",
        "http://127.0.0.1:8000/api/recommendations/suppliers",
        method="POST",
        payload={
            "demands": {prod_id: 500},
            "quotes": [
                {
                    "supplierId": sup_id,
                    "supplierName": "Test Supplier",
                    "productId": prod_id,
                    "unitPrice": 12.5
                }
            ]
        }
    )

    # Get valid code for forecasting
    req = urllib.request.Request("http://127.0.0.1:8000/api/v1/products", method="GET")
    with urllib.request.urlopen(req) as response:
        products = json.loads(response.read().decode('utf-8'))["products"]
        forecast_code = products[0]["product_code"]

    check(
        "Demand Forecasting (Chronos-2)",
        "http://127.0.0.1:8000/api/v1/forecast",
        method="POST",
        payload={
            "product_code": forecast_code,
            "weeks_ahead": 4
        }
    )
    print("\nAll AI checks completed.")
