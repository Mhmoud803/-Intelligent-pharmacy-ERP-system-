import pandas as pd
import numpy as np
from typing import List, Dict
from . import config
from .fuzzy import (
    TFN, RATING_SCALE, IMPORTANCE_SCALE,
    value_to_linguistic_rating, pca_score_to_importance
)


def rank_suppliers(
    features_df: pd.DataFrame,
    selected_criteria: List[str],
    pca_scores: pd.DataFrame
) -> pd.DataFrame:
    suppliers = features_df['SupplierName'].tolist()
    
    weights = {}
    for criterion in selected_criteria:
        pca_score = pca_scores[pca_scores['Criterion'] == criterion]['PCA_Score'].values[0]
        importance_level = pca_score_to_importance(pca_score)
        weights[criterion] = IMPORTANCE_SCALE[importance_level]
    
    print(f"\n{'='*60}")
    print("FUZZY TOPSIS RANKING")
    print(f"{'='*60}")
    print("  Criterion Weights:")
    for c, w in weights.items():
        print(f"    {c:20s}: {w}")
    
    decision_matrix = {}
    
    for supplier in suppliers:
        supplier_row = features_df[features_df['SupplierName'] == supplier].iloc[0]
        decision_matrix[supplier] = {}
        
        for criterion in selected_criteria:
            value = supplier_row[criterion]
            rating_level = value_to_linguistic_rating(value)
            decision_matrix[supplier][criterion] = RATING_SCALE[rating_level]
    
    normalized = {s: {} for s in suppliers}
    
    for criterion in selected_criteria:
        max_u = max(decision_matrix[s][criterion].u for s in suppliers)
        max_u = max(max_u, 1e-6)
        
        for supplier in suppliers:
            tfn = decision_matrix[supplier][criterion]
            normalized[supplier][criterion] = TFN(
                tfn.l / max_u,
                tfn.m / max_u,
                tfn.u / max_u
            )
    
    weighted = {s: {} for s in suppliers}
    
    for supplier in suppliers:
        for criterion in selected_criteria:
            weighted[supplier][criterion] = normalized[supplier][criterion] * weights[criterion]
    
    FPIS = TFN(1, 1, 1)
    FNIS = TFN(0, 0, 0)
    
    results = []
    
    for supplier in suppliers:
        supplier_row = features_df[features_df['SupplierName'] == supplier].iloc[0]
        
        d_positive = sum(weighted[supplier][c].distance_to(FPIS) for c in selected_criteria)
        
        d_negative = sum(weighted[supplier][c].distance_to(FNIS) for c in selected_criteria)
        
        cc_score = d_negative / (d_positive + d_negative + 1e-9)
        
        results.append({
            'Supplier': supplier,
            'SupplierID': supplier_row['SupplierID'],
            'CC_Score': round(cc_score, 4),
            'D_Positive': round(d_positive, 4),
            'D_Negative': round(d_negative, 4)
        })
    
    ranking_df = pd.DataFrame(results).sort_values('CC_Score', ascending=False).reset_index(drop=True)
    ranking_df['Rank'] = range(1, len(ranking_df) + 1)
    
    print(f"\n  Top 10 Suppliers:")
    display_cols = ['Rank', 'Supplier', 'CC_Score']
    print(ranking_df[display_cols].head(10).to_string(index=False))
    
    return ranking_df
