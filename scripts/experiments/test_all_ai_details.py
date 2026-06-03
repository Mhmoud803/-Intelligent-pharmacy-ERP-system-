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

def get_valid_db_records():
    conn = psycopg2.connect(**DB_CONFIG)
    cursor = conn.cursor()
    
    # Get a real supplier
    cursor.execute("SELECT supplier_id FROM supplier LIMIT 1")
    supplier_id = str(cursor.fetchone()[0])
    
    # Get a real product (normal)
    cursor.execute("SELECT product_id, name FROM products WHERE COALESCE(controlled_substance, false) = false LIMIT 1")
    normal_row = cursor.fetchone()
    normal_id = str(normal_row[0])
    normal_name = normal_row[1]
    
    # Get a controlled product
    cursor.execute("SELECT product_id, name FROM products WHERE controlled_substance = true LIMIT 1")
    controlled_row = cursor.fetchone()
    controlled_id = str(controlled_row[0]) if controlled_row else None
    controlled_name = controlled_row[1] if controlled_row else None
    
    conn.close()
    return supplier_id, normal_id, normal_name, controlled_id, controlled_name

def test_topsis():
    print("\n" + "="*80)
    print("1. TESTING SUPPLIER ANALYTICS (PCA + FUZZY TOPSIS)")
    print("="*80)
    url = "http://127.0.0.1:8000/api/analytics/suppliers"
    try:
        req = urllib.request.Request(url, method="GET")
        with urllib.request.urlopen(req, timeout=15) as response:
            body = json.loads(response.read().decode('utf-8'))
            print(f"HTTP Status: {response.status}")
            print(f"Status: {body.get('status')}")
            print(f"Data Source: {body.get('dataSource')}")
            print("Top Suppliers Ranked:")
            for s in body.get("suppliers", [])[:5]:
                print(f"  - Rank {s['rank']}: {s['name']} (ID: {s['supplierId']}) | CC Score: {s['ccScore']:.4f}")
    except Exception as e:
        print(f"ERROR: {e}")

def test_lead_time(supplier_id, normal_id, controlled_id):
    print("\n" + "="*80)
    print("2. TESTING LEAD TIME PREDICTION (XGBOOST)")
    print("="*80)
    
    # Test baseline case
    payload_baseline = {
        "supplierId": supplier_id,
        "productId": normal_id,
        "quantity": 10,
        "orderDate": "2026-06-17"  # Wednesday
    }
    # Test extreme case
    payload_extreme = {
        "supplierId": supplier_id,
        "productId": controlled_id if controlled_id else normal_id,
        "quantity": 1000,
        "orderDate": "2026-04-10"  # Friday in Ramadan
    }
    
    url = "http://127.0.0.1:8000/api/analytics/suppliers/predict-lead-time"
    
    for label, payload in [("Baseline Order", payload_baseline), ("Extreme/Restricted Order", payload_extreme)]:
        try:
            req = urllib.request.Request(url, method="POST")
            req.add_header('Content-Type', 'application/json')
            data = json.dumps(payload).encode('utf-8')
            with urllib.request.urlopen(req, data=data, timeout=10) as response:
                body = json.loads(response.read().decode('utf-8'))
                print(f"Scenario: {label}")
                print(f"  Inputs: Qty={payload['quantity']}, Date={payload['orderDate']}, Controlled={payload['productId'] == controlled_id}")
                print(f"  Predicted Lead Time: {body.get('predictedLeadTimeDays')} days")
        except Exception as e:
            print(f"ERROR on {label}: {e}")

def test_recommendations(supplier_id, normal_id, normal_name):
    print("\n" + "="*80)
    print("3. TESTING SUPPLIER RECOMMENDATIONS (PuLP / MILP OPTIMIZATION)")
    print("="*80)
    
    url = "http://127.0.0.1:8000/api/recommendations/suppliers"
    payload = {
        "demands": {normal_id: 500},
        "quotes": [
            {
                "supplierId": supplier_id,
                "supplierName": "United Pharma Corp",
                "productId": normal_id,
                "unitPrice": 12.5
            },
            {
                "supplierId": "999",
                "supplierName": "Cheap Alternate Corp",
                "productId": normal_id,
                "unitPrice": 10.0
            }
        ],
        "objective": "balanced"
    }
    
    try:
        req = urllib.request.Request(url, method="POST")
        req.add_header('Content-Type', 'application/json')
        data = json.dumps(payload).encode('utf-8')
        with urllib.request.urlopen(req, data=data, timeout=15) as response:
            body = json.loads(response.read().decode('utf-8'))
            print(f"HTTP Status: {response.status}")
            print(f"Objective: {body.get('objective')}")
            print("Summary:")
            print(f"  - Total Cost: {body['summary']['totalCost']} EGP")
            print(f"  - Average Performance Score: {body['summary']['avgPerformanceScore']:.4f}")
            print(f"  - Allocated Suppliers Count: {body['summary']['usedSuppliersCount']}")
            print("Allocations:")
            for alloc in body.get("allocations", []):
                print(f"  - Supplier: {alloc.get('Supplier')} | Product ID: {alloc.get('ProductID')} | Qty: {alloc.get('Quantity')} units | Price: {alloc.get('UnitPrice')} EGP | Lead Time: {alloc.get('predictedLeadTime')} days")
    except Exception as e:
        print(f"ERROR: {e}")

def test_forecasting():
    print("\n" + "="*80)
    print("4. TESTING DEMAND FORECASTING (CHRONOS-2 NLP TIME-SERIES)")
    print("="*80)
    
    forecast_code = "S3"
    product_name = "سرنجة 3سم ماسكو"
    print(f"Testing demand forecast for Product: {product_name} (Code: {forecast_code})")
    
    url = "http://127.0.0.1:8000/api/v1/forecast"
    payload = {
        "product_code": forecast_code,
        "weeks_ahead": 4
    }
    
    try:
        req = urllib.request.Request(url, method="POST")
        req.add_header('Content-Type', 'application/json')
        data = json.dumps(payload).encode('utf-8')
        with urllib.request.urlopen(req, data=data, timeout=30) as response:
            body = json.loads(response.read().decode('utf-8'))
            print(f"HTTP Status: {response.status}")
            print(f"Product Code: {body.get('product_code')}")
            print(f"Item Name: {body.get('item_name')}")
            print(f"Historical Mean Weekly Sales: {body.get('avg_weekly_demand')} units")
            print(f"History Length: {body.get('history_weeks')} weeks")
            print(f"Safety Stock Recommendation: {body.get('safety_stock')} units")
            print(f"Recommended Order Quantity: {body.get('recommended_order')} units")
            print("Forecasted Weekly Demands:")
            for point in body.get("weeks_forecast", []):
                print(f"  - Week {point['week']}: Prediction={point['forecast']:.2f} (80% CI: [{point['lower_80']:.2f}, {point['upper_80']:.2f}], 95% CI: [{point['lower_95']:.2f}, {point['upper_95']:.2f}])")
    except Exception as e:
        print(f"ERROR: {e}")

if __name__ == "__main__":
    supplier_id, normal_id, normal_name, controlled_id, controlled_name = get_valid_db_records()
    
    test_topsis()
    test_lead_time(supplier_id, normal_id, controlled_id)
    test_recommendations(supplier_id, normal_id, normal_name)
    test_forecasting()
    print("\n" + "="*80)
    print("ALL AI MODULE VERIFICATIONS COMPLETED")
    print("="*80)
