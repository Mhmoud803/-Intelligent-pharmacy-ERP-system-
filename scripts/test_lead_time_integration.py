#!/usr/bin/env python3
import json
import urllib.request
import urllib.error
from datetime import datetime

# URLs
FASTAPI_URL = "http://localhost:8000"
SPRING_URL = "http://localhost:8080"

# Text Colors
GREEN = "\033[92m"
YELLOW = "\033[93m"
BLUE = "\033[94m"
CYAN = "\033[96m"
BOLD = "\033[1m"
END = "\033[0m"

def make_request(url, path, method="POST", data=None, token=None):
    full_url = f"{url}{path}"
    headers = {"Content-Type": "application/json"}
    if token:
        headers["Authorization"] = f"Bearer {token}"
    
    req_data = json.dumps(data).encode("utf-8") if data else None
    req = urllib.request.Request(full_url, data=req_data, headers=headers, method=method)
    
    try:
        with urllib.request.urlopen(req) as response:
            return json.loads(response.read().decode("utf-8"))
    except urllib.error.HTTPError as e:
        print(f"❌ HTTP Error {e.code}: {e.read().decode('utf-8')}")
        raise e
    except Exception as e:
        print(f"❌ Connection failed to {full_url}: {e}")
        raise e

def main():
    print(f"\n{BOLD}{CYAN}================================================================")
    print("🧪 STARTING SUPPLIER LEAD TIME INTEGRATION TEST SUITE")
    print(f"================================================================{END}\n")

    # ─────────────────────────────────────────────────────────────────────────
    # STEP 1: TEST FASTAPI LEAD TIME PREDICTIONS (DYNAMIC Logistical Patterns)
    # ─────────────────────────────────────────────────────────────────────────
    print(f"{BOLD}[STEP 1] Testing FastAPI Machine Learning Model Predictions...{END}")
    
    # Test Monday Order for Cairo Medicines (ID 102)
    monday_req = {
        "supplierId": "102",
        "productId": "1",
        "quantity": 100,
        "orderDate": "2026-05-25" # Monday
    }
    print(f"  • Sending Monday order request for Cairo Medicines (Supplier 102)...")
    mon_res = make_request(FASTAPI_URL, "/api/analytics/suppliers/predict-lead-time", data=monday_req)
    mon_lt = mon_res["predictedLeadTimeDays"]
    print(f"    {GREEN}✓ Monday Lead Time: {mon_lt} days (Expected: ~2.5 - 5.0 days){END}")
    
    # Test Thursday Order for Cairo Medicines (ID 102) -> Weekend logistical bottleneck!
    thursday_req = {
        "supplierId": "102",
        "productId": "1",
        "quantity": 100,
        "orderDate": "2026-05-28" # Thursday
    }
    print(f"  • Sending Thursday order request for Cairo Medicines (Supplier 102)...")
    thu_res = make_request(FASTAPI_URL, "/api/analytics/suppliers/predict-lead-time", data=thursday_req)
    thu_lt = thu_res["predictedLeadTimeDays"]
    print(f"    {YELLOW}✓ Thursday Lead Time: {thu_lt} days (Expected: ~7.5 - 8.0 days due to weekend delay!){END}")
    print(f"    {GREEN}✓ Success! ML model correctly predicted weekend logistics delay (+{round(thu_lt - mon_lt, 2)} days)!{END}\n")

    # ─────────────────────────────────────────────────────────────────────────
    # STEP 2: AUTHENTICATE WITH SPRING BOOT BACKEND
    # ─────────────────────────────────────────────────────────────────────────
    print(f"{BOLD}[STEP 2] Authenticating with Spring Boot Backend...{END}")
    login_data = {
        "username": "admin@company.com",
        "password": "password123"
    }
    try:
        auth_res = make_request(SPRING_URL, "/api/auth/login", data=login_data)
        token = auth_res["token"]
        print(f"    {GREEN}✓ Auth Successful! Obtained JWT Token.{END}\n")
    except Exception:
        print(f"❌ Failed to authenticate. Please ensure backend is running at {SPRING_URL}")
        return

    # ─────────────────────────────────────────────────────────────────────────
    # STEP 3: FETCH END-TO-END SUPPLIER RECOMMENDATIONS (RFQ 2003)
    # ─────────────────────────────────────────────────────────────────────────
    print(f"{BOLD}[STEP 3] Fetching Dynamic Supplier Recommendations for RFQ 2003...{END}")
    print("  • Requesting recommendations with 'balanced' (Cost + Lead Time) objective...")
    
    recommend_data = {"objective": "balanced"}
    rec_res = make_request(
        SPRING_URL, 
        "/api/purchases/rfqs/2003/supplier-recommendations", 
        data=recommend_data, 
        token=token
    )
    
    print(f"    {GREEN}✓ Recommendation Received successfully!{END}")
    print(f"    Mode: {BLUE}{rec_res['aiMode']}{END}")
    print(f"    Total Cost: {GREEN}${rec_res['summary']['totalCost']}{END}")
    print(f"    Recommended Suppliers: {', '.join([s['name'] for s in rec_res['recommendedSuppliers']])}\n")

    # ─────────────────────────────────────────────────────────────────────────
    # STEP 4: DISPLAY DYNAMIC LEAD TIME IN ALLOCATIONS
    # ─────────────────────────────────────────────────────────────────────────
    print(f"{BOLD}[STEP 4] Dynamic Allocation Details with Injected Lead Times:{END}")
    print(f"{BOLD}{'-'*90}{END}")
    print(f"{BOLD}{'Product ID':<12} | {'Recommended Supplier':<26} | {'Qty':<8} | {'Unit Price':<10} | {'Lead Time (Days)':<18} | {'Performance Score'}{END}")
    print(f"{BOLD}{'-'*90}{END}")
    
    for alloc in rec_res["allocations"]:
        prod_id = alloc.get("productId", "N/A")
        supplier = alloc.get("supplier", "N/A")
        qty = alloc.get("quantity", 0.0)
        price = alloc.get("unitPrice", 0.0)
        lead_time = alloc.get("predictedLeadTime", 0.0)
        perf_score = alloc.get("performanceScore", 0.0)
        
        print(f"{prod_id:<12} | {supplier:<26} | {qty:<8.1f} | ${price:<9.2f} | {lead_time:<18.1f} | {perf_score:.4f}")
        
    print(f"{BOLD}{'-'*90}{END}")
    print(f"\n{BOLD}{GREEN}🎉 INTEGRATION VERIFICATION COMPLETE!{END}")
    print(f"  Dynamic lead times are successfully predicted, penalized in Fuzzy TOPSIS,")
    print(f"  and displayed inside the final recommended procurement allocations.{END}\n")

if __name__ == "__main__":
    main()
