import pandas as pd
import numpy as np
import psycopg2
from sklearn.model_selection import train_test_split, GridSearchCV
from sklearn.ensemble import RandomForestRegressor
from sklearn.linear_model import LinearRegression
import xgboost as xgb
from sklearn.metrics import mean_absolute_error, r2_score
import joblib
import os
import warnings
warnings.filterwarnings('ignore')

DB_CONFIG = {
    "host": "localhost",
    "port": 5433,
    "dbname": "pharmacy_db",
    "user": "admin",
    "password": "supersecretpassword",
}

def get_data():
    conn = psycopg2.connect(**DB_CONFIG)
    query = """
    WITH po_grouping AS (
        SELECT
            l.supplier_id,
            l.order_date,
            l.actual_delivery_date,
            COUNT(DISTINCT l.product_id) as order_complexity,
            SUM(l.units_ordered) as total_units_ordered,
            SUM(l.units_ordered * l.unit_price) as total_order_value,
            SUM(CASE WHEN p.controlled_substance THEN l.units_ordered ELSE 0 END)::float / NULLIF(SUM(l.units_ordered), 0) as percentage_special_handling
        FROM ai_supplier_order_log l
        JOIN products p ON p.product_id = l.product_id
        WHERE l.actual_delivery_date IS NOT NULL
        GROUP BY l.supplier_id, l.order_date, l.actual_delivery_date
    )
    SELECT * FROM po_grouping;
    """
    df = pd.read_sql(query, conn)
    conn.close()
    return df

def feature_engineering(df):
    df['order_date'] = pd.to_datetime(df['order_date'])
    df['actual_delivery_date'] = pd.to_datetime(df['actual_delivery_date'])
    df['lead_time_days'] = (df['actual_delivery_date'] - df['order_date']).dt.days
    df['lead_time_days'] = df['lead_time_days'].clip(lower=1)
    df['weekday'] = df['order_date'].dt.weekday
    df['is_egypt_weekend'] = df['weekday'].apply(lambda x: 1 if x in [3, 4] else 0)
    df['month_of_year'] = df['order_date'].dt.month
    df['value_per_unit'] = df['total_order_value'] / df['total_units_ordered'].replace(0, 1)
    df['complexity_ratio'] = df['order_complexity'] / df['total_units_ordered'].replace(0, 1)
    df['log_total_units'] = np.log1p(df['total_units_ordered'])
    df['log_order_value'] = np.log1p(df['total_order_value'])
    df['total_special_units'] = df['percentage_special_handling'] * df['total_units_ordered']
    df['weekend_regulatory_trap'] = df['is_egypt_weekend'] * (df['percentage_special_handling'] > 0).astype(int)
    df['ramadan_backlog'] = df['month_of_year'].isin([3, 4]).astype(int) * (df['total_units_ordered'] > 200).astype(int)
    df['summer_heat_cold_chain'] = df['month_of_year'].isin([7, 8]).astype(int) * (df['percentage_special_handling'] > 0).astype(int)
    
    df_features = df[['order_complexity', 'total_units_ordered', 'total_order_value', 
                      'percentage_special_handling', 'is_egypt_weekend', 'month_of_year',
                      'value_per_unit', 'complexity_ratio', 'log_total_units', 
                      'log_order_value', 'total_special_units', 
                      'weekend_regulatory_trap', 'ramadan_backlog', 'summer_heat_cold_chain']]
                      
    return df_features, df['lead_time_days']

def main():
    df = get_data()
    X, y = feature_engineering(df)
    X_train, X_test, y_train, y_test = train_test_split(X, y, test_size=0.2, random_state=42)
    
    xgb_model = xgb.XGBRegressor(learning_rate=0.05, max_depth=3, n_estimators=200, random_state=42)
    xgb_model.fit(X_train, y_train)
    
    preds = xgb_model.predict(X_test)
    r2 = r2_score(y_test, preds)
    
    os.makedirs('ai/app/models', exist_ok=True)
    payload = {
        "model": xgb_model,
        "features": list(X.columns),
        "metrics": {"r2": r2, "mae": mean_absolute_error(y_test, preds)},
        "trained_samples_count": len(df)
    }
    joblib.dump(payload, 'ai/app/models/lead_time_model.pkl')
    print("Saved baseline payload!")

if __name__ == "__main__":
    main()
