"""
src/backorder.py
================
Component 3 – Backorder & Anomaly ML Pipeline.

Two-phase architecture:

  Phase 1 – TRAIN on Kaggle "Predict Product Backorders" dataset
      Learns backorder precursors from ~15 K labelled SKUs.
      Handles the 7.4:1 class imbalance via SMOTE (if available).

  Phase 2 – INFER on local pharmacy data
      Engineers Kaggle-equivalent features from weekly pharmacy sales +
      optional Chronos-2 forecast output, then scores each pharmacy SKU
      with a backorder risk probability and binary flag.

Feature Bridge (Kaggle column → local engineering)
---------------------------------------------------
  national_inv           mean_weekly_qty × national_inv_multiplier
  lead_time              config.default_lead_time  (constant; enrich from supplier data)
  in_transit_qty         0  (not tracked locally; conservative assumption)
  forecast_3_month       Chronos-2 sum weeks 1-13  OR  mean × 13
  forecast_6_month       Chronos-2 sum weeks 1-26  OR  mean × 26
  forecast_9_month       Chronos-2 sum weeks 1-39  OR  mean × 39
  sales_1_month          tail sum last 4 weeks
  sales_3_month          tail sum last 13 weeks
  sales_6_month          tail sum last 26 weeks
  sales_9_month          tail sum last 39 weeks (all history)
  min_bank               safety-stock proxy: 1.28 × σ × √lead_time  (paper Eq. 2)
  pieces_past_due        0  (conservative)
  local_bo_qty           0  (conservative)
  perf_6_month_avg       1.0  (ideal; enrich from supplier KPIs)
  perf_12_month_avg      1.0
  stock_cover_weeks      national_inv / (sales_1_month/4 + ε)
  demand_volatility      CV of weekly sales (std / mean)
  forecast_vs_sales_ratio forecast_3_month / (sales_3_month + ε)
"""

from __future__ import annotations

import logging
import warnings
from pathlib import Path
from typing import Dict, List, Optional, Tuple

import numpy as np
import pandas as pd
from sklearn.ensemble import RandomForestClassifier
from sklearn.metrics import classification_report, roc_auc_score
from sklearn.model_selection import train_test_split

try:
    import xgboost as xgb
    _XGB_AVAILABLE = True
except ImportError:
    _XGB_AVAILABLE = False

try:
    import lightgbm as lgb
    _LGB_AVAILABLE = True
except ImportError:
    _LGB_AVAILABLE = False

try:
    from imblearn.over_sampling import SMOTE
    _SMOTE_AVAILABLE = True
except ImportError:
    _SMOTE_AVAILABLE = False

warnings.filterwarnings("ignore", category=UserWarning)

from .config import AnalyticsConfig

logger = logging.getLogger(__name__)

# ── Constants ─────────────────────────────────────────────────────────────────
_TARGET_COL: str = "went_on_backorder"

FEATURE_NAMES: List[str] = [
    "national_inv",
    "lead_time",
    "in_transit_qty",
    "forecast_3_month",
    "forecast_6_month",
    "forecast_9_month",
    "sales_1_month",
    "sales_3_month",
    "sales_6_month",
    "sales_9_month",
    "min_bank",
    "pieces_past_due",
    "local_bo_qty",
    "perf_6_month_avg",
    "perf_12_month_avg",
    # Engineered ratio features
    "stock_cover_weeks",
    "demand_volatility",
    "forecast_vs_sales_ratio",
]


class BackorderPipeline:
    """
    Train on Kaggle backorder data → infer risk on local pharmacy data.

    Parameters
    ----------
    config : AnalyticsConfig, optional
        Shared configuration object.
    """

    def __init__(self, config: Optional[AnalyticsConfig] = None) -> None:
        self.config = config or AnalyticsConfig()
        self.model: Optional[object] = None
        self._feature_names: List[str] = FEATURE_NAMES
        self._is_trained: bool = False

    # ── PHASE 1 – TRAIN ───────────────────────────────────────────────────────
    def train_on_kaggle(
        self,
        kaggle_csv: str | Path,
        evaluate: bool = True,
    ) -> "BackorderPipeline":
        """
        Load the Kaggle backorder CSV, preprocess, train a classifier, and
        optionally log a held-out evaluation report.

        Parameters
        ----------
        kaggle_csv : str | Path
        evaluate   : bool  – print metrics on held-out test split.

        Returns
        -------
        self  (for method chaining)
        """
        logger.info(
            "BackorderPipeline: loading Kaggle dataset from '%s' …", kaggle_csv
        )
        raw = pd.read_csv(kaggle_csv)
        logger.info(
            "  Raw shape: %s | Target: %s",
            raw.shape,
            raw[_TARGET_COL].value_counts().to_dict(),
        )

        X, y = self._preprocess_kaggle(raw)
        logger.info("  Preprocessed feature matrix: %s", X.shape)

        if evaluate:
            X_train, X_test, y_train, y_test = train_test_split(
                X, y, test_size=self.config.test_size, stratify=y, random_state=42
            )
        else:
            X_train, y_train = X, y

        X_train, y_train = self._resample(X_train, y_train)
        logger.info(
            "  Training set after resampling: %d rows | positives: %d",
            len(y_train), int(y_train.sum()),
        )

        self.model = self._build_model()
        logger.info("  Training %s …", type(self.model).__name__)
        self.model.fit(X_train, y_train)
        self._is_trained = True

        if evaluate:
            y_prob = self.model.predict_proba(X_test)[:, 1]
            y_pred = (y_prob >= self.config.risk_threshold).astype(int)
            auc = roc_auc_score(y_test, y_prob)
            logger.info(
                "  Held-out evaluation (threshold=%.2f):\n%s\n  ROC-AUC = %.4f",
                self.config.risk_threshold,
                classification_report(y_test, y_pred, digits=4),
                auc,
            )

        return self

    # ── PHASE 2 – INFER ───────────────────────────────────────────────────────
    def infer_on_pharmacy(
        self,
        weekly_df: pd.DataFrame,
        forecast_df: Optional[pd.DataFrame] = None,
    ) -> pd.DataFrame:
        """
        Engineer Kaggle-equivalent features from local pharmacy weekly data
        and return a per-product backorder risk DataFrame.

        Parameters
        ----------
        weekly_df : pd.DataFrame
            Columns: ['product_code', 'item_name', 'week_start', 'qty_sold']
        forecast_df : pd.DataFrame, optional
            Chronos-2 output with columns:
            ['product_code', 'week_start', 'forecast_qty']

        Returns
        -------
        pd.DataFrame
            Sorted by backorder_risk_proba descending.
            Columns: product_code, item_name, backorder_risk_proba,
                     backorder_risk_flag, + all engineered features.
        """
        if not self._is_trained:
            raise RuntimeError(
                "Model not trained. Call train_on_kaggle() first."
            )

        logger.info(
            "BackorderPipeline: engineering features for %d products …",
            weekly_df["product_code"].nunique(),
        )

        features_df = self._engineer_pharmacy_features(weekly_df, forecast_df)
        X_infer = features_df[self._feature_names].fillna(0.0)

        proba = self.model.predict_proba(X_infer)[:, 1]
        flag = (proba >= self.config.risk_threshold).astype(int)

        features_df["backorder_risk_proba"] = np.round(proba, 4)
        features_df["backorder_risk_flag"] = flag

        logger.info(
            "  %d / %d products flagged as Backorder Risk (threshold=%.2f)",
            int(flag.sum()), len(features_df), self.config.risk_threshold,
        )
        return (
            features_df
            .sort_values("backorder_risk_proba", ascending=False)
            .reset_index(drop=True)
        )

    # ── PRIVATE – Kaggle preprocessing ────────────────────────────────────────
    def _preprocess_kaggle(
        self, raw: pd.DataFrame
    ) -> Tuple[pd.DataFrame, pd.Series]:
        df = raw.copy()

        # Keep training split only
        if "Validation" in df.columns:
            df = df[df["Validation"] == 0].drop(columns=["Validation"])

        # Drop low-signal / identifier columns
        drop_cols = [
            "sku", "deck_risk", "oe_constraint", "ppap_risk",
            "stop_auto_buy", "rev_stop", "potential_issue",
        ]
        df = df.drop(columns=[c for c in drop_cols if c in df.columns])

        # Impute lead_time median (paper section 6.2)
        if df["lead_time"].isna().any():
            median_lt = df["lead_time"].median()
            df["lead_time"] = df["lead_time"].fillna(median_lt)
            logger.debug("  lead_time nulls imputed with median=%.1f", median_lt)

        # Cap 99th-percentile outliers per numeric column
        numeric_cols = df.select_dtypes(include=np.number).columns.difference(
            [_TARGET_COL]
        )
        for col in numeric_cols:
            cap = df[col].quantile(0.99)
            df[col] = df[col].clip(upper=cap)

        df = _add_ratio_features(df)

        y = df[_TARGET_COL].astype(int)
        X = df[self._feature_names]
        return X, y

    # ── PRIVATE – Pharmacy feature engineering ────────────────────────────────
    def _engineer_pharmacy_features(
        self,
        weekly_df: pd.DataFrame,
        forecast_df: Optional[pd.DataFrame],
    ) -> pd.DataFrame:
        all_weeks = sorted(weekly_df["week_start"].unique())
        forecast_lookup = _build_forecast_lookup(forecast_df)
        
        # Load supplier-product mapping from PostgreSQL database
        supplier_mapping = _get_product_supplier_info()
        
        records: List[Dict] = []

        for product, group in weekly_df.groupby("product_code"):
            series = (
                group.set_index("week_start")["qty_sold"]
                .reindex(all_weeks, fill_value=0.0)
                .sort_index()
            )
            item_name = (
                group["item_name"].iloc[0]
                if "item_name" in group.columns
                else str(product)
            )
            records.append(
                _build_feature_row(
                    product_code=product,
                    item_name=item_name,
                    series=series,
                    forecast_lookup=forecast_lookup,
                    config=self.config,
                    supplier_mapping=supplier_mapping,
                )
            )

        return pd.DataFrame(records)

    # ── PRIVATE – Model builder ───────────────────────────────────────────────
    def _build_model(self) -> object:
        mt = self.config.model_type.lower()

        if mt == "xgboost" and _XGB_AVAILABLE:
            logger.info("  Using XGBoost classifier.")
            return xgb.XGBClassifier(
                n_estimators=400,
                max_depth=6,
                learning_rate=0.05,
                subsample=0.8,
                colsample_bytree=0.8,
                min_child_weight=5,
                scale_pos_weight=1,
                eval_metric="logloss",
                random_state=42,
                n_jobs=-1,
                verbosity=0,
            )

        if mt == "lightgbm" and _LGB_AVAILABLE:
            logger.info("  Using LightGBM classifier.")
            return lgb.LGBMClassifier(
                n_estimators=400,
                max_depth=6,
                learning_rate=0.05,
                subsample=0.8,
                colsample_bytree=0.8,
                min_child_samples=20,
                random_state=42,
                n_jobs=-1,
                verbose=-1,
            )

        logger.info("  Using RandomForest classifier (fallback).")
        return RandomForestClassifier(
            n_estimators=300,
            max_depth=10,
            min_samples_leaf=5,
            class_weight="balanced",
            random_state=42,
            n_jobs=-1,
        )

    # ── PRIVATE – Resampling ──────────────────────────────────────────────────
    @staticmethod
    def _resample(
        X: pd.DataFrame, y: pd.Series
    ) -> Tuple[pd.DataFrame, pd.Series]:
        if _SMOTE_AVAILABLE:
            try:
                smote = SMOTE(random_state=42, k_neighbors=5)
                X_res, y_res = smote.fit_resample(X, y)
                logger.info(
                    "  SMOTE resampling: %d → %d rows", len(y), len(y_res)
                )
                return pd.DataFrame(X_res, columns=X.columns), pd.Series(y_res)
            except Exception as exc:
                logger.warning("  SMOTE failed (%s) — using original data.", exc)
        return X, y


# ── Module-level helpers ──────────────────────────────────────────────────────
def _add_ratio_features(df: pd.DataFrame) -> pd.DataFrame:
    """Add engineered ratio features shared by Kaggle preprocessing & local inference."""
    EPS = 1e-6
    df = df.copy()
    weekly_demand = df["sales_1_month"] / 4.0
    df["stock_cover_weeks"] = df["national_inv"] / (weekly_demand + EPS)
    df["demand_volatility"] = (
        (df["sales_9_month"] - df["sales_6_month"]) / (df["sales_9_month"] + EPS)
    ).abs()
    df["forecast_vs_sales_ratio"] = df["forecast_3_month"] / (
        df["sales_3_month"] + EPS
    )
    return df


def _build_forecast_lookup(
    forecast_df: Optional[pd.DataFrame],
) -> Dict[str, Dict[str, float]]:
    """Convert Chronos-2 forecast DataFrame into a product-keyed horizon-sum lookup."""
    if forecast_df is None or forecast_df.empty:
        return {}
    required = {"product_code", "week_start", "forecast_qty"}
    if not required.issubset(forecast_df.columns):
        logger.warning(
            "forecast_df missing columns %s — falling back to extrapolation.",
            required - set(forecast_df.columns),
        )
        return {}
    lookup: Dict[str, Dict[str, float]] = {}
    for product, grp in forecast_df.groupby("product_code"):
        fc = grp.sort_values("week_start")["forecast_qty"].values
        n = len(fc)
        lookup[product] = {
            "fc_3m": float(np.sum(fc[: min(13, n)])),
            "fc_6m": float(np.sum(fc[: min(26, n)])),
            "fc_9m": float(np.sum(fc[: min(39, n)])),
        }
    return lookup


def _get_product_supplier_info() -> Dict[str, Tuple[str, float]]:
    """
    Query database for each product's primary supplier_id (most frequent)
    and average order quantity from public.ai_supplier_order_log.
    Returns a dict: {product_id: (supplier_id, avg_units_ordered)}
    """
    import psycopg2
    from app.supplier.db_loader import DB_CONFIG
    
    mapping = {}
    query = """
        WITH supplier_counts AS (
            SELECT
                product_id::text as product_id,
                supplier_id::text as supplier_id,
                COUNT(*) as order_count,
                AVG(units_ordered) as avg_units_ordered,
                ROW_NUMBER() OVER(PARTITION BY product_id ORDER BY COUNT(*) DESC, SUM(units_ordered) DESC) as rn
            FROM public.ai_supplier_order_log
            GROUP BY product_id, supplier_id
        )
        SELECT
            product_id,
            supplier_id,
            avg_units_ordered
        FROM supplier_counts
        WHERE rn = 1
    """
    try:
        conn = psycopg2.connect(**DB_CONFIG)
        try:
            with conn.cursor() as cursor:
                cursor.execute(query)
                for prod_id, supp_id, avg_qty in cursor.fetchall():
                    mapping[str(prod_id)] = (str(supp_id), float(avg_qty))
        finally:
            conn.close()
    except Exception as e:
        logger.warning("Could not load product-supplier mapping from DB: %s. Using empty mapping.", e)
    return mapping


def _build_feature_row(
    product_code: str,
    item_name: str,
    series: pd.Series,
    forecast_lookup: Dict,
    config: AnalyticsConfig,
    supplier_mapping: Dict[str, Tuple[str, float]],
) -> Dict:
    """Compute all Kaggle-equivalent features for a single pharmacy product."""
    EPS = 1e-6
    s = series.values.astype(float)
    n = len(s)

    def tail_sum(weeks: int) -> float:
        return float(np.sum(s[-min(weeks, n) :]))

    sales_1m = tail_sum(4)
    sales_3m = tail_sum(13)
    sales_6m = tail_sum(26)
    sales_9m = tail_sum(39)

    mean_weekly = float(np.mean(s)) if n > 0 else 0.0
    std_weekly = float(np.std(s, ddof=1)) if n > 1 else 0.0

    national_inv = mean_weekly * config.default_national_inv_multiplier

    # Calculate dynamic lead time using the XGBoost LeadTimePredictor
    lead_time_days = None
    supplier_id = None
    avg_qty = None
    
    if str(product_code) in supplier_mapping:
        supplier_id, avg_qty = supplier_mapping[str(product_code)]
    else:
        # Fallback values if product is not in database
        supplier_id = "104"
        avg_qty = 100.0

    # Ensure the product_id passed is a valid UUID, or use a default database product UUID
    import uuid
    valid_product_uuid = None
    try:
        uuid.UUID(str(product_code))
        valid_product_uuid = str(product_code)
    except ValueError:
        # Fallback to an arbitrary product UUID in the database (e.g. Ciprofloxacin)
        valid_product_uuid = "88445782-cac8-417b-8496-ff0c8bc4e644"

    try:
        from app.supplier.lead_time_predictor import LeadTimePredictor
        from datetime import datetime
        
        predictor = LeadTimePredictor()
        current_date_str = datetime.now().strftime("%Y-%m-%d")
        
        # Predict lead time in days
        lead_time_days = predictor.predict_lead_time(
            supplier_id=supplier_id,
            product_id=valid_product_uuid,
            quantity=int(max(1, avg_qty)),
            order_date_str=current_date_str,
            order_complexity=1
        )
    except Exception as exc:
        logger.warning(
            "LeadTimePredictor failed for product %s (uuid fallback %s), supplier %s: %s. Using default lead time.",
            product_code, valid_product_uuid, supplier_id, exc
        )
        lead_time_days = config.default_lead_time * 7.0  # Convert default weeks to days (e.g. 2.0 * 7 = 14)

    # Lead time in weeks for min_bank calculation (std_weekly is weekly, so weeks match units)
    lead_time_weeks = lead_time_days / 7.0
    min_bank = 1.28 * std_weekly * np.sqrt(lead_time_weeks)

    if product_code in forecast_lookup:
        fc = forecast_lookup[product_code]
        fc_3m = fc.get("fc_3m", mean_weekly * 13)
        fc_6m = fc.get("fc_6m", mean_weekly * 26)
        fc_9m = fc.get("fc_9m", mean_weekly * 39)
    else:
        fc_3m, fc_6m, fc_9m = mean_weekly * 13, mean_weekly * 26, mean_weekly * 39

    weekly_demand_rate = sales_1m / 4.0
    stock_cover_weeks = national_inv / (weekly_demand_rate + EPS)
    demand_volatility = std_weekly / (mean_weekly + EPS)
    forecast_vs_sales_ratio = fc_3m / (sales_3m + EPS)

    return {
        "product_code": product_code,
        "item_name": item_name,
        "national_inv": round(national_inv, 2),
        "lead_time": round(lead_time_days, 2),  # model expects lead time in days for Kaggle scale
        "in_transit_qty": 0.0,
        "forecast_3_month": round(fc_3m, 2),
        "forecast_6_month": round(fc_6m, 2),
        "forecast_9_month": round(fc_9m, 2),
        "sales_1_month": round(sales_1m, 2),
        "sales_3_month": round(sales_3m, 2),
        "sales_6_month": round(sales_6m, 2),
        "sales_9_month": round(sales_9m, 2),
        "min_bank": round(min_bank, 2),
        "pieces_past_due": 0.0,
        "local_bo_qty": 0.0,
        "perf_6_month_avg": 1.0,
        "perf_12_month_avg": 1.0,
        "stock_cover_weeks": round(stock_cover_weeks, 4),
        "demand_volatility": round(demand_volatility, 4),
        "forecast_vs_sales_ratio": round(forecast_vs_sales_ratio, 4),
    }