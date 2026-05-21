import pandas as pd
import numpy as np
from typing import Tuple
from . import config


def compute_supplier_features(orders: pd.DataFrame, suppliers: pd.DataFrame) -> pd.DataFrame:
    features_list = []
    
    for _, supplier in suppliers.iterrows():
        supplier_id = supplier['SupplierID']
        supplier_name = supplier['SupplierName']
        
        supplier_orders = orders[orders['SupplierID'] == supplier_id].sort_values('OrderDate')
        total_deals = len(supplier_orders)
        
        if total_deals == 0:
            continue
        
        long_window = supplier_orders.tail(config.LONG_WINDOW_DEALS)
        short_window = supplier_orders.tail(config.SHORT_WINDOW_DEALS)
        prev_window = long_window.head(max(0, len(long_window) - len(short_window)))
        
        on_time_rate = long_window['DeliveredOnTime'].mean()
        
        total_ordered = long_window['UnitsOrdered'].sum()
        total_received = long_window['UnitsReceived'].sum()
        fill_rate = total_received / total_ordered if total_ordered > 0 else 0
        
        total_defective = long_window['DefectiveUnits'].sum()
        quality_rate = 1 - (total_defective / total_received) if total_received > 0 else 0
        
        avg_price = long_window['UnitPrice'].mean()
        
        if len(prev_window) > 0:
            short_on_time = short_window['DeliveredOnTime'].mean()
            prev_on_time = prev_window['DeliveredOnTime'].mean()
            on_time_trend = short_on_time - prev_on_time
            
            short_quality = 1 - (short_window['DefectiveUnits'].sum() / 
                                max(short_window['UnitsReceived'].sum(), 1))
            prev_quality = 1 - (prev_window['DefectiveUnits'].sum() / 
                               max(prev_window['UnitsReceived'].sum(), 1))
            quality_trend = short_quality - prev_quality
        else:
            on_time_trend = 0.0
            quality_trend = 0.0
        
        features_list.append({
            'SupplierID': supplier_id,
            'SupplierName': supplier_name,
            'OnTimeRate': round(on_time_rate, 4),
            'FillRate': round(np.clip(fill_rate, 0, 1), 4),
            'QualityRate': round(np.clip(quality_rate, 0, 1), 4),
            'AvgPrice': round(avg_price, 2),
            'OnTimeTrend': round(on_time_trend, 4),
            'QualityTrend': round(quality_trend, 4)
        })
    
    features_df = pd.DataFrame(features_list)
    return features_df


def normalize_features(features_df: pd.DataFrame) -> pd.DataFrame:
    norm_df = features_df.copy()
    
    rate_cols = ['OnTimeRate', 'FillRate', 'QualityRate']
    for col in rate_cols:
        norm_df[col] = norm_df[col] * 10
    
    min_price = features_df['AvgPrice'].min()
    max_price = features_df['AvgPrice'].max()
    if max_price > min_price:
        norm_df['PriceScore'] = 10 * (1 - (features_df['AvgPrice'] - min_price) / (max_price - min_price))
    else:
        norm_df['PriceScore'] = 5.0
    norm_df['PriceScore'] = norm_df['PriceScore'].round(4)
    
    trend_cols = ['OnTimeTrend', 'QualityTrend']
    for col in trend_cols:
        clipped = np.clip(features_df[col], -1, 1)
        norm_df[col] = ((clipped + 1) / 2 * 10).round(4)
    
    return norm_df
