import pandas as pd
from pulp import (
    LpProblem, LpMinimize, LpVariable, 
    lpSum, PULP_CBC_CMD, LpStatus, value as lp_value
)
from typing import Any, Dict, List, Optional, Tuple
from . import config


def build_supplier_product_data(
    ranking_df: pd.DataFrame,
    features_df: pd.DataFrame,
    orders_df: pd.DataFrame,
    products: List[str],
    top_n: int = 5
) -> pd.DataFrame:
    top_suppliers = ranking_df.head(top_n)['Supplier'].tolist()
    scores = dict(zip(ranking_df['Supplier'], ranking_df['CC_Score']))
    
    data = []
    
    for supplier in top_suppliers:
        supplier_id = features_df[features_df['SupplierName'] == supplier]['SupplierID'].values[0]
        score = scores[supplier]
        
        for product in products:
            rfq_key = (supplier, product)
            
            if rfq_key in config.RFQ_PRICES:
                quoted_price = config.RFQ_PRICES[rfq_key]
            else:
                continue
            
            data.append({
                'SupplierID': supplier_id,
                'Supplier': supplier,
                'ProductID': product,
                'AvgPrice': round(quoted_price, 2),
                'PerformanceScore': score
            })
    
    return pd.DataFrame(data)


def build_supplier_product_data_from_quotes(
    ranking_df: pd.DataFrame,
    quotes: List[Dict[str, Any]],
    demands: Dict[str, float],
    top_n: int = 5,
) -> pd.DataFrame:
    """
    Build a supplier-product dataset for optimization from RFQ quotes supplied by the caller (backend).

    Expected quote keys:
      - supplierId (str)   : ERP supplier identifier
      - supplierName (str) : display name (must match ranking_df Supplier naming for ccScore lookup)
      - productId (str)
      - unitPrice (float)

    Scoring & gating policy:
      - Suppliers inside the top-N ranking get their TOPSIS ccScore.
      - Suppliers OUTSIDE the top-N (or unranked entirely) are *still allowed* —
        they get a neutral score equal to the mean CC_Score of the full ranking.
        This keeps a real, priced quote from being silently discarded just because
        the supplier hasn't climbed into the top-N yet (which is especially
        important when the AI is running on synthetic / sparse history).
      - Neutral fallback keeps ranking informative (top-N suppliers still have
        higher PerformanceScore, so a 'balanced' objective still prefers them),
        but never zero, so avgPerformanceScore is never 0 just from filtering.
    """
    if ranking_df.empty:
        return pd.DataFrame()

    products = set(demands.keys())
    score_by_id = dict(zip(ranking_df["SupplierID"].astype(str), ranking_df["CC_Score"]))
    score_by_name = dict(zip(ranking_df["Supplier"], ranking_df["CC_Score"]))

    neutral_score = float(ranking_df["CC_Score"].mean()) if not ranking_df.empty else 0.5
    if pd.isna(neutral_score):
        neutral_score = 0.5

    data = []
    for q in quotes:
        product_id = str(q.get("productId", ""))
        if product_id not in products:
            continue

        supplier_id = str(q.get("supplierId", ""))
        supplier_name = str(q.get("supplierName", ""))

        unit_price = q.get("unitPrice", None)
        if unit_price is None:
            continue

        score = score_by_id.get(supplier_id, None)
        if score is None:
            score = score_by_name.get(supplier_name, None)
        if score is None:
            score = neutral_score

        # Dynamic AI Lead Time Prediction & TOPSIS Score Penalization
        try:
            from app.supplier.lead_time_predictor import LeadTimePredictor
            predictor = LeadTimePredictor()
            qty = demands.get(product_id, 100.0)
            
            # Predict lead time (defaulting to today's date)
            order_date_str = pd.Timestamp.now().strftime("%Y-%m-%d")
            predicted_lead_time = predictor.predict_lead_time(supplier_id, product_id, int(qty), order_date_str)
        except Exception as e:
            print(f"[WARN] Lead time prediction failed for supplier {supplier_id}, product {product_id}: {e}")
            predicted_lead_time = 4.0

        # Calculate dynamic score: penalize the TOPSIS score based on predicted lead time
        # E.g. every day of delay above a baseline of 2.0 days penalizes the score by 8%
        lead_time_penalty = max(0.0, float(predicted_lead_time) - 2.0) * 0.08
        dynamic_score = max(0.05, float(score) * (1.0 - lead_time_penalty))

        data.append({
            "SupplierID": supplier_id,
            "Supplier": supplier_name,
            "ProductID": product_id,
            "AvgPrice": round(float(unit_price), 2),
            "PerformanceScore": float(dynamic_score),
            "PredictedLeadTime": float(predicted_lead_time)
        })

    if not data:
        return pd.DataFrame()

    df = pd.DataFrame(data)
    return df.drop_duplicates(subset=["SupplierID", "Supplier", "ProductID"], keep="last").reset_index(drop=True)


def optimize_allocation(
    supplier_product_data: pd.DataFrame,
    demands: Dict[str, float],
    objective: str = "cost",
    *,
    cost_weight: float = 1.0,
    performance_weight: float = 0.0,
    min_suppliers: Optional[int] = None,
    max_suppliers: Optional[int] = None,
    max_suppliers_per_product: Optional[int] = None,
    min_order_qty: Optional[float] = None,
) -> Tuple[pd.DataFrame, float, float]:
    products = list(demands.keys())
    suppliers = supplier_product_data['Supplier'].unique().tolist()
    
    prob = LpProblem("Supplier_Allocation_MinCost", LpMinimize)
    
    qty = LpVariable.dicts(
        "Qty",
        ((p, s) for p in products for s in suppliers),
        lowBound=0,
        cat='Continuous'
    )
    
    select = LpVariable.dicts(
        "Select",
        ((p, s) for p in products for s in suppliers),
        cat='Binary'
    )
    
    supplier_used = LpVariable.dicts(
        "SupplierUsed",
        suppliers,
        cat='Binary'
    )
    
    def get_data(supplier: str, product: str):
        row = supplier_product_data[
            (supplier_product_data['Supplier'] == supplier) &
            (supplier_product_data['ProductID'] == product)
        ]
        if len(row) > 0:
            return row.iloc[0]
        return None
    
    total_cost = lpSum([
        get_data(s, p)['AvgPrice'] * qty[p, s]
        for p in products for s in suppliers
        if get_data(s, p) is not None
    ])

    total_perf = lpSum([
        get_data(s, p)["PerformanceScore"] * qty[p, s]
        for p in products for s in suppliers
        if get_data(s, p) is not None
    ])

    # Objective:
    # - "cost": minimise total cost only
    # - "balanced": minimise cost while preferring higher performance (ccScore)
    if objective == "balanced":
        prob += (cost_weight * total_cost) - (performance_weight * total_perf)
    else:
        prob += total_cost
    
    for p in products:
        prob += lpSum([qty[p, s] for s in suppliers]) == demands[p], f"Demand_{p}"
    
    for p in products:
        for s in suppliers:
            data = get_data(s, p)
            if data is None:
                prob += qty[p, s] == 0, f"NoData_{p}_{s}"
    
    big_m = sum(demands.values()) * 2
    for p in products:
        for s in suppliers:
            prob += qty[p, s] <= big_m * select[p, s], f"Link_Qty_Select_{p}_{s}"
    
    for p in products:
        for s in suppliers:
            min_q = config.MIN_ORDER_QTY if min_order_qty is None else float(min_order_qty)
            prob += qty[p, s] >= min_q * select[p, s], f"MinQty_{p}_{s}"
    
    for s in suppliers:
        for p in products:
            prob += select[p, s] <= supplier_used[s], f"Link_{p}_{s}"
        prob += supplier_used[s] <= lpSum([select[p, s] for p in products]), f"Used_{s}"
    
    total_used = lpSum([supplier_used[s] for s in suppliers])
    min_s = config.MIN_SUPPLIERS if min_suppliers is None else int(min_suppliers)
    max_s = config.MAX_SUPPLIERS if max_suppliers is None else int(max_suppliers)
    prob += total_used >= min_s, "MinSuppliers"
    prob += total_used <= max_s, "MaxSuppliers"
    
    for p in products:
        suppliers_for_product = lpSum([select[p, s] for s in suppliers])
        max_sp = config.MAX_SUPPLIERS_PER_PRODUCT if max_suppliers_per_product is None else int(max_suppliers_per_product)
        prob += suppliers_for_product <= max_sp, f"MaxSuppliersPerProduct_{p}"
    
    prob.solve(PULP_CBC_CMD(msg=0))
    
    if LpStatus[prob.status] != 'Optimal':
        return pd.DataFrame(), float('inf'), 0.0
    
    results = []
    calculated_cost = 0.0
    calculated_reliability = 0.0
    
    for p in products:
        for s in suppliers:
            quantity = lp_value(qty[p, s]) or 0
            if quantity > 0.01:
                data = get_data(s, p)
                cost = quantity * data['AvgPrice']
                calculated_cost += cost
                calculated_reliability += quantity * data['PerformanceScore']
                
                results.append({
                    'ProductID': p,
                    'Supplier': s,
                    'Quantity': round(quantity, 0),
                    'UnitPrice': data['AvgPrice'],
                    'Cost': round(cost, 2),
                    'PerformanceScore': round(data['PerformanceScore'], 4),
                    'predictedLeadTime': round(float(data.get('PredictedLeadTime', 4.0)), 2)
                })
    
    return pd.DataFrame(results), calculated_cost, calculated_reliability

