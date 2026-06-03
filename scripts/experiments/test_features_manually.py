import joblib
import pandas as pd
import numpy as np
import os

MODEL_PATH = "ai/app/models/lead_time_model.pkl"

if not os.path.exists(MODEL_PATH):
    print("Model not found at", MODEL_PATH)
    exit(1)

payload = joblib.load(MODEL_PATH)
model = payload["model"]
features = payload["features"]
metrics = payload["metrics"]

print(f"Model loaded: R2={metrics.get('r2')}, MAE={metrics.get('mae')}")
print(f"Features expected: {features}")

def make_prediction_df(qty, unit_price, is_controlled, day_of_week, month):
    is_egypt_weekend = 1 if day_of_week in [3, 4] else 0
    total_order_value = qty * unit_price
    perc_special = 1.0 if is_controlled else 0.0
    
    features_dict = {
        'order_complexity': 1,
        'total_units_ordered': qty,
        'total_order_value': total_order_value,
        'percentage_special_handling': perc_special,
        'is_egypt_weekend': is_egypt_weekend,
        'month_of_year': month,
        'value_per_unit': unit_price,
        'complexity_ratio': 1.0 / max(1.0, qty),
        'log_total_units': np.log1p(qty),
        'log_order_value': np.log1p(total_order_value),
        'total_special_units': qty if is_controlled else 0.0,
        'weekend_regulatory_trap': 1 if (is_egypt_weekend and is_controlled) else 0,
        'ramadan_backlog': 1 if (month in [3, 4] and qty > 200) else 0,
        'summer_heat_cold_chain': 1 if (month in [7, 8] and is_controlled) else 0
    }
    
    input_df = pd.DataFrame([features_dict])[features]
    return input_df

# Let's check Scenario 1: Normal product (Amoxicillin, cost=15), qty=10, Wed, Jan (month=1)
df1 = make_prediction_df(qty=10, unit_price=15.0, is_controlled=False, day_of_week=2, month=1)
pred1 = model.predict(df1)[0]
print("\n--- Scenario 1 ---")
print(df1.to_dict(orient='records')[0])
print(f"Raw prediction: {pred1}")

# Let's check Scenario 4: Controlled product (Ibuprofen, cost=8), qty=10, Fri, Jan (month=1)
df4 = make_prediction_df(qty=10, unit_price=8.0, is_controlled=True, day_of_week=4, month=1)
pred4 = model.predict(df4)[0]
print("\n--- Scenario 4 ---")
print(df4.to_dict(orient='records')[0])
print(f"Raw prediction: {pred4}")

# Let's check Scenario 7: Controlled product (Ibuprofen, cost=8), qty=1000, Fri, April (month=4)
df7 = make_prediction_df(qty=1000, unit_price=8.0, is_controlled=True, day_of_week=4, month=4)
pred7 = model.predict(df7)[0]
print("\n--- Scenario 7 ---")
print(df7.to_dict(orient='records')[0])
print(f"Raw prediction: {pred7}")

# Let's check if we predict for high complexity
df_complex = make_prediction_df(qty=1000, unit_price=8.0, is_controlled=True, day_of_week=4, month=4)
df_complex['order_complexity'] = 8  # normal complexity in training data
pred_complex = model.predict(df_complex)[0]
print("\n--- Scenario 7 with Complexity=8 ---")
print(f"Raw prediction: {pred_complex}")
