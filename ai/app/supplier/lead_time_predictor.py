import os
import logging
import joblib
import pandas as pd
import numpy as np
from typing import Tuple, Dict, Any
import math
import psycopg2

from sklearn.model_selection import train_test_split, GridSearchCV
import xgboost as xgb
from sklearn.metrics import mean_absolute_error, r2_score

from app.supplier.db_loader import count_real_orders, _get_connection as get_db_connection

logger = logging.getLogger(__name__)

DATA_DIR = os.path.join(os.path.dirname(os.path.dirname(__file__)), "models")
MODEL_PATH = os.path.join(DATA_DIR, "lead_time_model.pkl")

class LeadTimePredictor:
    _instance = None
    _model = None
    _features = []
    _metrics = {}
    _trained_samples_count = 0

    def __new__(cls, *args, **kwargs):
        if not cls._instance:
            cls._instance = super(LeadTimePredictor, cls).__new__(cls, *args, **kwargs)
            os.makedirs(DATA_DIR, exist_ok=True)
            cls._instance.load_model()
        return cls._instance

    def load_model(self) -> bool:
        """Load the serialized payload (XGBoost model + metadata) from disk."""
        if os.path.exists(MODEL_PATH):
            try:
                payload = joblib.load(MODEL_PATH)
                self._model = payload.get("model")
                self._features = payload.get("features", [])
                self._metrics = payload.get("metrics", {})
                self._trained_samples_count = payload.get("trained_samples_count", 0)
                logger.info(f"Loaded XGBoost lead time model. Trained on {self._trained_samples_count} samples. R2: {self._metrics.get('r2', 'N/A')}")
                return True
            except Exception as e:
                logger.error(f"Failed to load lead time model: {e}")
        return False

    def train_model(self) -> Dict[str, Any]:
        """
        Shadow Deployment Guardrail:
        Extracts data, trains a new XGBoost model, compares the R2 against the current model.
        Only saves the new model if it outperforms the current one.
        """
        logger.info("Initializing Lead Time Predictor Shadow Deployment Pipeline...")
        
        # 1. Fetch training data (uses same query as experiments)
        conn = get_db_connection()
        query = """
        WITH po_grouping AS (
            SELECT
                l.supplier_id,
                l.order_date,
                l.actual_delivery_date,
                COUNT(DISTINCT l.product_id) as order_complexity,
                SUM(l.units_ordered) as total_units_ordered,
                SUM(l.units_ordered * l.unit_price) as total_order_value,
                SUM(CASE WHEN COALESCE(p.controlled_substance, false) THEN l.units_ordered ELSE 0 END)::float / NULLIF(SUM(l.units_ordered), 0) as percentage_special_handling
            FROM ai_supplier_order_log l
            JOIN products p ON p.product_id = l.product_id
            WHERE l.actual_delivery_date IS NOT NULL
            GROUP BY l.supplier_id, l.order_date, l.actual_delivery_date
        )
        SELECT * FROM po_grouping;
        """
        df = pd.read_sql(query, conn)
        conn.close()

        current_count = len(df)
        if current_count == 0:
            return {"status": "error", "message": "No historical data to train on."}
            
        # Threshold Logic: Retrain every 1000 new records
        if self._model is not None:
            if (current_count - self._trained_samples_count) < 1000:
                logger.info(f"Retraining skipped. Only {current_count - self._trained_samples_count} new records. 1000 needed.")
                return {
                    "status": "skipped",
                    "message": "Not enough new records to justify retraining.",
                    "currentCount": current_count,
                    "trainedCount": self._trained_samples_count
                }

        # 2. Advanced Feature Engineering
        df['order_date'] = pd.to_datetime(df['order_date'])
        df['actual_delivery_date'] = pd.to_datetime(df['actual_delivery_date'])
        
        df['lead_time_days'] = (df['actual_delivery_date'] - df['order_date']).dt.days
        df['lead_time_days'] = df['lead_time_days'].clip(lower=1)
        
        df['weekday'] = df['order_date'].dt.weekday
        df['is_egypt_weekend'] = df['weekday'].apply(lambda x: 1 if x in [3, 4] else 0)
        df['month_of_year'] = df['order_date'].dt.month
        
        # Cyclical month encoding
        df['month_sin'] = np.sin(2.0 * np.pi * df['month_of_year'] / 12.0)
        df['month_cos'] = np.cos(2.0 * np.pi * df['month_of_year'] / 12.0)
        
        df['total_units'] = df['total_units_ordered']
        df['value_per_unit'] = df['total_order_value'] / df['total_units_ordered'].replace(0, 1)
        df['complexity_ratio'] = df['order_complexity'] / df['total_units_ordered'].replace(0, 1)
        
        df['weekend_regulatory_trap'] = df['is_egypt_weekend'] * (df['percentage_special_handling'] > 0).astype(int)
        df['summer_heat_cold_chain'] = df['month_of_year'].isin([7, 8]).astype(int) * (df['percentage_special_handling'] > 0).astype(int)
        df['ramadan_backlog'] = df['month_of_year'].isin([3, 4]).astype(int) * (df['total_units_ordered'] > 200).astype(int)
        
        feature_cols = [
            'total_units',
            'order_complexity',
            'complexity_ratio',
            'value_per_unit',
            'percentage_special_handling',
            'is_egypt_weekend',
            'month_sin',
            'month_cos',
            'weekend_regulatory_trap',
            'summer_heat_cold_chain',
            'ramadan_backlog'
        ]
                        
        X = df[feature_cols]
        y = df['lead_time_days']
        
        X_train, X_test, y_train, y_test = train_test_split(X, y, test_size=0.2, random_state=42)

        # 3. Train Shadow Model (XGBoost)
        xgb_model = xgb.XGBRegressor(learning_rate=0.05, max_depth=3, n_estimators=200, random_state=42)
        xgb_model.fit(X_train, y_train)
        
        preds = xgb_model.predict(X_test)
        new_r2 = float(r2_score(y_test, preds))
        new_mae = float(mean_absolute_error(y_test, preds))
        
        current_r2 = self._metrics.get('r2', -float('inf'))
        
        # 4. Shadow Deployment Guardrail
        if new_r2 > current_r2:
            payload = {
                "model": xgb_model,
                "features": feature_cols,
                "metrics": {"r2": new_r2, "mae": new_mae},
                "trained_samples_count": current_count
            }
            joblib.dump(payload, MODEL_PATH)
            
            # Reload immediately into memory
            self._model = xgb_model
            self._features = feature_cols
            self._metrics = payload["metrics"]
            self._trained_samples_count = current_count
            
            logger.info(f"Shadow Deployment Success! New model (R2: {new_r2:.3f}) beat old model (R2: {current_r2:.3f}).")
            return {
                "status": "success",
                "message": "New model trained and deployed.",
                "metrics": payload["metrics"]
            }
        else:
            logger.warning(f"Shadow Deployment Guardrail Triggered. New model (R2: {new_r2:.3f}) did NOT beat old model (R2: {current_r2:.3f}). Discarding.")
            return {
                "status": "discarded",
                "message": "New model discarded due to lower R2 score.",
                "new_metrics": {"r2": new_r2, "mae": new_mae},
                "old_metrics": self._metrics
            }

    def predict_lead_time(
        self, 
        supplier_id: str, 
        product_id: str, 
        quantity: int, 
        order_date_str: str, 
        order_complexity: int = 1
    ) -> float:
        """
        Dynamically engineers features for a single RFQ prediction and uses the XGBoost model.
        """
        if self._model is None:
            logger.info("Cold Start: Model missing. Triggering training...")
            res = self.train_model()
            if self._model is None:
                return 4.0  # Safe fallback if training fails
                
        # 1. Fetch product details
        conn = get_db_connection()
        cursor = conn.cursor()
        cursor.execute("SELECT cost, COALESCE(controlled_substance, false) FROM products WHERE product_id = %s", (product_id,))
        row = cursor.fetchone()
        conn.close()
        
        unit_price = float(row[0]) if row else 10.0
        is_controlled = bool(row[1]) if row else False
        
        # 2. Synthesize features
        qty = float(quantity)
        order_dt = pd.to_datetime(order_date_str)
        day_of_week = order_dt.weekday()
        month = order_dt.month
        
        is_egypt_weekend = 1 if day_of_week in [3, 4] else 0
        perc_special = 1.0 if is_controlled else 0.0
        
        month_sin = np.sin(2.0 * np.pi * month / 12.0)
        month_cos = np.cos(2.0 * np.pi * month / 12.0)
        
        complexity = int(order_complexity) if order_complexity is not None else 1
        
        features_dict = {
            'total_units': qty,
            'order_complexity': complexity,
            'complexity_ratio': float(complexity) / max(1.0, qty),
            'value_per_unit': unit_price,
            'percentage_special_handling': perc_special,
            'is_egypt_weekend': is_egypt_weekend,
            'month_sin': month_sin,
            'month_cos': month_cos,
            'weekend_regulatory_trap': 1 if (is_egypt_weekend and is_controlled) else 0,
            'summer_heat_cold_chain': 1 if (month in [7, 8] and is_controlled) else 0,
            'ramadan_backlog': 1 if (month in [3, 4] and qty > 200) else 0
        }
        
        input_df = pd.DataFrame([features_dict])[self._features]
        
        # 3. Predict using XGBoost
        prediction = float(self._model.predict(input_df)[0])
        predicted_days = max(1.0, round(prediction, 2))
        
        return predicted_days
