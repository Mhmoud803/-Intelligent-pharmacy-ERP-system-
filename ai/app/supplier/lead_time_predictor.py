import os
import logging
import joblib
import pandas as pd
import numpy as np
from typing import Tuple, Dict, Any

from sklearn.compose import ColumnTransformer
from sklearn.preprocessing import OneHotEncoder
from sklearn.ensemble import RandomForestRegressor
from sklearn.pipeline import Pipeline

from app.supplier.db_loader import load_supplier_data, count_real_orders

logger = logging.getLogger(__name__)

# Caching file path inside app/data
DATA_DIR = os.path.join(os.path.dirname(os.path.dirname(__file__)), "data")
MODEL_PATH = os.path.join(DATA_DIR, "lead_time_model.joblib")

class LeadTimePredictor:
    _instance = None
    _model_pipeline: Pipeline = None
    _trained_suppliers = set()
    _trained_products = set()

    def __new__(cls, *args, **kwargs):
        if not cls._instance:
            cls._instance = super(LeadTimePredictor, cls).__new__(cls, *args, **kwargs)
            os.makedirs(DATA_DIR, exist_ok=True)
            # Try to load existing model on initialization
            cls._instance.load_model()
        return cls._instance

    def load_model(self) -> bool:
        """Load the serialized Scikit-Learn Pipeline from disk."""
        if os.path.exists(MODEL_PATH):
            try:
                payload = joblib.load(MODEL_PATH)
                self._model_pipeline = payload["pipeline"]
                self._trained_suppliers = payload["suppliers"]
                self._trained_products = payload["products"]
                logger.info(f"Loaded existing lead time model from {MODEL_PATH}. "
                            f"Known Suppliers: {len(self._trained_suppliers)}, Products: {len(self._trained_products)}")
                return True
            except Exception as e:
                logger.error(f"Failed to load lead time model: {e}. Will trigger retraining.")
        return False

    MIN_REQUIRED_REAL_ORDERS = 50

    def train_model(self) -> Dict[str, Any]:
        """Load completed purchase order history from DB, train model, and serialize."""
        logger.info("Initializing Lead Time Predictor training pipeline...")

        # Check database count threshold before training
        real_count = count_real_orders()
        if real_count < self.MIN_REQUIRED_REAL_ORDERS:
            logger.warning(f"Training aborted. Only {real_count} real orders found in PostgreSQL. Required: {self.MIN_REQUIRED_REAL_ORDERS}.")
            return {
                "status": "awaiting_data",
                "message": f"Model training paused. Currently at {real_count}/{self.MIN_REQUIRED_REAL_ORDERS} required completed orders.",
                "currentOrders": real_count,
                "requiredOrders": self.MIN_REQUIRED_REAL_ORDERS
            }

        # 1. Load data
        suppliers_df, orders_df, data_source = load_supplier_data()
        
        if orders_df.empty:
            logger.warning("No historical order data available in database to train model.")
            return {"status": "error", "message": "No historical data in DB."}

        # 2. Engineer Target variable (actual lead time in days)
        orders = orders_df.copy()
        orders["LeadTimeDays"] = (orders["ReceiptDate"] - orders["OrderDate"]).dt.days
        
        # 3. Engineer temporal features
        orders["DayOfWeek"] = orders["OrderDate"].dt.weekday
        orders["Month"] = orders["OrderDate"].dt.month

        # 4. Prepare training features (X) and target (y)
        feature_cols = ["SupplierID", "ProductID", "UnitsOrdered", "DayOfWeek", "Month"]
        X = orders[feature_cols]
        y = orders["LeadTimeDays"]

        # Keep track of category sets for cold start detection
        self._trained_suppliers = set(orders["SupplierID"].astype(str).unique())
        self._trained_products = set(orders["ProductID"].astype(str).unique())

        # 5. Define ML Pipeline
        categorical_features = ["SupplierID", "ProductID"]
        
        preprocessor = ColumnTransformer(
            transformers=[
                ("cat", OneHotEncoder(handle_unknown="ignore", sparse_output=False), categorical_features)
            ],
            remainder="passthrough"
        )

        pipeline = Pipeline(steps=[
            ("preprocessor", preprocessor),
            ("regressor", RandomForestRegressor(n_estimators=100, max_depth=10, random_state=42))
        ])

        # 6. Fit the pipeline
        pipeline.fit(X, y)
        self._model_pipeline = pipeline

        # Calculate basic training metrics for reporting
        predictions = pipeline.predict(X)
        mae = float(np.mean(np.abs(predictions - y)))
        r2 = float(pipeline.score(X, y))

        # 7. Serialize to disk
        payload = {
            "pipeline": pipeline,
            "suppliers": self._trained_suppliers,
            "products": self._trained_products,
            "trained_at": pd.Timestamp.now().isoformat(),
            "metrics": {"mae": round(mae, 3), "r2": round(r2, 3)}
        }
        
        joblib.dump(payload, MODEL_PATH)
        logger.info(f"Model successfully trained & saved to {MODEL_PATH}. MAE: {mae:.3f}, R2: {r2:.3f}")
        
        return {
            "status": "success",
            "dataSource": data_source,
            "metrics": payload["metrics"],
            "trainedSuppliers": len(self._trained_suppliers),
            "trainedProducts": len(self._trained_products)
        }

    def predict_lead_time(self, supplier_id: str, product_id: str, quantity: int, order_date_str: str) -> Tuple[float, bool]:
        """
        Predict the delivery lead time for a given supplier, product, quantity, and date.
        
        Returns:
            predicted_days (float)
            is_cold_start (bool)
        """
        # Check database count threshold before prediction/loading
        real_count = count_real_orders()
        if real_count < self.MIN_REQUIRED_REAL_ORDERS:
            logger.info(f"Cold Start / Bootstrap Mode active. Returning default 4.0 days.")
            return 4.0, True

        # Parse inputs
        sup_id_str = str(supplier_id)
        prod_id_str = str(product_id)
        
        # 1. Cold Start / Dynamic Handling for unknown or newly entered suppliers
        if not self._model_pipeline or sup_id_str not in self._trained_suppliers:
            # Re-attempt loading or quick online retraining if pipeline is uninitialized
            if not self._model_pipeline:
                logger.info("Pipeline uninitialized. Attempting dynamic load/train...")
                if not self.load_model():
                    self.train_model()
            
            # Double check if still unknown (Brand new supplier with 0 historical logs)
            if not self._model_pipeline or sup_id_str not in self._trained_suppliers:
                logger.info(f"Cold Start detected for Supplier ID: {sup_id_str}. Returning safe default 4.0 days.")
                return 4.0, True

        try:
            # 2. Preprocess input date
            order_dt = pd.to_datetime(order_date_str)
            day_of_week = order_dt.weekday()
            month = order_dt.month
            
            # 3. Create DataFrame matching training columns
            input_df = pd.DataFrame([{
                "SupplierID": sup_id_str,
                "ProductID": prod_id_str,
                "UnitsOrdered": float(quantity),
                "DayOfWeek": day_of_week,
                "Month": month
            }])
            
            # 4. Predict using cached pipeline
            prediction = self._model_pipeline.predict(input_df)[0]
            # Ensure prediction is physically reasonable (at least 1 day) and apply ceiling (no fractions)
            import math
            predicted_days = float(max(1.0, math.ceil(prediction)))
            return predicted_days, False
            
        except Exception as e:
            logger.error(f"Inference failed with error: {e}. Falling back to default.")
            return 4.0, True
