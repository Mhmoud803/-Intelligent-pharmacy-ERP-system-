import pandas as pd
import numpy as np
from typing import Tuple
from . import config

def generate_synthetic_data() -> Tuple[pd.DataFrame, pd.DataFrame]:
    np.random.seed(42)
    
    n_suppliers = config.N_SUPPLIERS
    supplier_ids = [f"S{i:02d}" for i in range(1, n_suppliers + 1)]
    
    suppliers = pd.DataFrame({
        'SupplierID': supplier_ids,
        'SupplierName': [f"Supplier_{i:02d}" for i in range(1, n_suppliers + 1)]
    })
    
    products = [f'Product_{chr(65+i)}' for i in range(config.N_PRODUCTS)]
    date_range = pd.date_range(
        end=pd.Timestamp.today(), 
        periods=config.ORDER_HISTORY_DAYS, 
        freq='D'
    )
    
    records = []
    
    for idx, supplier_id in enumerate(supplier_ids):
        base_on_time = np.random.uniform(0.45, 0.99)
        base_fill = np.random.uniform(0.65, 1.0)
        base_quality = np.random.uniform(0.70, 0.99)
        base_price = np.random.uniform(5.0, 22.0)
        
        n_orders = np.random.randint(8, 60)
        order_dates = np.random.choice(date_range, size=n_orders, replace=True)
        
        for order_date in sorted(order_dates):
            product = np.random.choice(products)
            units_ordered = np.random.randint(50, 200)
            
            is_on_time = 1 if np.random.random() < base_on_time else 0
            fill_rate = np.clip(np.random.normal(base_fill, 0.08), 0.6, 1.0)
            units_received = int(units_ordered * fill_rate)
            
            defect_rate = np.clip(np.random.normal(1 - base_quality, 0.025), 0, 0.12)
            defective_units = int(units_received * defect_rate)
            
            lead_time = np.random.randint(3, 10) if is_on_time else np.random.randint(12, 20)
            
            unit_price = base_price * np.random.uniform(0.92, 1.08)
            
            records.append({
                'SupplierID': supplier_id,
                'ProductID': product,
                'OrderDate': order_date,
                'ReceiptDate': order_date + pd.Timedelta(days=lead_time),
                'UnitsOrdered': units_ordered,
                'UnitsReceived': units_received,
                'DefectiveUnits': defective_units,
                'DeliveredOnTime': is_on_time,
                'UnitPrice': round(unit_price, 2)
            })
    
    orders = pd.DataFrame(records).sort_values(['SupplierID', 'OrderDate']).reset_index(drop=True)
    
    print(f"  → Generated {len(suppliers)} suppliers and {len(orders)} order records.")
    return suppliers, orders
