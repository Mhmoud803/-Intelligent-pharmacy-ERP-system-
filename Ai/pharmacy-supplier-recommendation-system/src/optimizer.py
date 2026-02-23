import pandas as pd
from pulp import (
    LpProblem, LpMinimize, LpVariable, 
    lpSum, PULP_CBC_CMD, LpStatus, value as lp_value
)
from typing import Dict, List, Tuple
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


def optimize_allocation(
    supplier_product_data: pd.DataFrame,
    demands: Dict[str, float],
    objective: str = 'cost'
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
            prob += qty[p, s] >= config.MIN_ORDER_QTY * select[p, s], f"MinQty_{p}_{s}"
    
    for s in suppliers:
        for p in products:
            prob += select[p, s] <= supplier_used[s], f"Link_{p}_{s}"
        prob += supplier_used[s] <= lpSum([select[p, s] for p in products]), f"Used_{s}"
    
    total_used = lpSum([supplier_used[s] for s in suppliers])
    prob += total_used >= config.MIN_SUPPLIERS, "MinSuppliers"
    prob += total_used <= config.MAX_SUPPLIERS, "MaxSuppliers"
    
    for p in products:
        suppliers_for_product = lpSum([select[p, s] for s in suppliers])
        prob += suppliers_for_product <= config.MAX_SUPPLIERS_PER_PRODUCT, f"MaxSuppliersPerProduct_{p}"
    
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
                    'PerformanceScore': round(data['PerformanceScore'], 4)
                })
    
    return pd.DataFrame(results), calculated_cost, calculated_reliability

