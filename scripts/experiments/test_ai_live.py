import urllib.request
import json

def test_endpoint(name, url, method="GET", payload=None):
    print(f"Testing {name}...")
    try:
        req = urllib.request.Request(url, method=method)
        if payload:
            req.add_header('Content-Type', 'application/json')
            data = json.dumps(payload).encode('utf-8')
        else:
            data = None
            
        with urllib.request.urlopen(req, data=data, timeout=5) as response:
            status = response.status
            body = response.read().decode('utf-8')
            print(f"  [OK] Status: {status}")
            print(f"  [Response]: {body[:200]}...\n")
    except Exception as e:
        print(f"  [ERROR] {e}\n")

if __name__ == "__main__":
    print("=== LIVE AI API HEALTH CHECK ===\n")
    
    test_endpoint(
        name="Analytics Endpoint", 
        url="http://127.0.0.1:8000/api/analytics/suppliers"
    )
    
    test_endpoint(
        name="Predict Lead Time Endpoint", 
        url="http://127.0.0.1:8000/api/analytics/suppliers/predict-lead-time",
        method="POST",
        payload={
            "supplierId": "104", 
            "productId": "5", 
            "quantity": 500, 
            "orderDate": "2026-06-05"
        }
    )
    
    test_endpoint(
        name="Supplier Recommendations",
        url="http://127.0.0.1:8000/api/recommendations/suppliers",
        method="POST",
        payload={
            "demands": {"5": 500},
            "quotes": [
                {
                    "supplierId": "104",
                    "supplierName": "Test",
                    "productId": "5",
                    "unitPrice": 10.0
                }
            ]
        }
    )
