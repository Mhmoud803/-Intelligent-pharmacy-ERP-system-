import numpy as np
import pandas as pd
from sklearn.decomposition import PCA
from sklearn.preprocessing import StandardScaler
from typing import List, Tuple
from . import config
from .fuzzy import pca_score_to_importance


def compute_pca_weights(features_df: pd.DataFrame, criteria: List[str]) -> Tuple[pd.DataFrame, List[str]]:
    data = features_df[criteria].fillna(0).values
    
    scaler = StandardScaler()
    scaled_data = scaler.fit_transform(data)
    
    pca = PCA()
    pca.fit(scaled_data)
    
    components = pca.components_
    variance_ratio = pca.explained_variance_ratio_
    cumulative_variance = np.cumsum(variance_ratio)
    
    n_components = np.argmax(cumulative_variance >= config.PCA_VARIANCE_THRESHOLD) + 1
    n_components = max(1, min(n_components, len(criteria)))
    
    importance = np.zeros(len(criteria))
    for i in range(n_components):
        importance += variance_ratio[i] * np.abs(components[i])
    
    if importance.max() > importance.min():
        importance = (importance - importance.min()) / (importance.max() - importance.min()) * 10
    else:
        importance = np.full_like(importance, 5.0)
    
    pca_results = pd.DataFrame({
        'Criterion': criteria,
        'PCA_Score': importance.round(4),
        'Importance_Level': [pca_score_to_importance(s) for s in importance]
    }).sort_values('PCA_Score', ascending=False).reset_index(drop=True)
    
    n_select = min(config.N_CRITERIA_SELECT, len(criteria))
    selected_criteria = pca_results.head(n_select)['Criterion'].tolist()
    
    print(f"\n{'='*60}")
    print("PCA CRITERIA WEIGHTING RESULTS")
    print(f"{'='*60}")
    print(f"  Components retained: {n_components}")
    print(f"  Cumulative variance explained: {cumulative_variance[n_components-1]:.2%}")
    print(f"\n  Criterion Importance Ranking:")
    for i, row in pca_results.iterrows():
        marker = "→" if row['Criterion'] in selected_criteria else " "
        print(f"    {marker} {row['Criterion']:20s}  Score: {row['PCA_Score']:.3f}  ({row['Importance_Level']})")
    print(f"\n  Selected top {n_select} criteria for TOPSIS ranking.")
    
    return pca_results, selected_criteria
