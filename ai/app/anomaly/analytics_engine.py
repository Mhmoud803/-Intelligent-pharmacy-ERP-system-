"""
app/analytics_engine.py
────────────────────────
Singleton wrapper — mirrors the role of forecaster.py in the Demand Forecasting project.

Initialised ONCE at API startup (lifespan):
  1. Fits TurnoverClassifier on the full weekly matrix
  2. Fits SeasonalityDetector
  3. Trains BackorderPipeline on Kaggle data → infers on pharmacy data
  4. Caches the merged per-product results DataFrame

All subsequent API requests read from the in-memory cache — zero re-computation.
"""

import logging
import sys
from pathlib import Path
from typing import Optional

import pandas as pd

from .config      import AnalyticsConfig
from .turnover    import TurnoverClassifier
from .seasonality import SeasonalityDetector
from .backorder   import BackorderPipeline

logger = logging.getLogger(__name__)

KAGGLE_CSV = Path(__file__).parent.parent / "data" / "kaggle_backorder.csv"

_DEFAULT_CFG = AnalyticsConfig(
    fast_activity_pct         = 0.55,
    fast_volume_pct           = 0.75,
    slow_volume_pct           = 0.25,
    min_weeks_history         = 4,
    cv_seasonal_min           = 0.50,
    cv_noise_max              = 1.20,
    min_active_weeks_seasonal = 8,
    model_type                = "xgboost",
    risk_threshold            = 0.40,
    default_lead_time         = 2.0,
    default_national_inv_multiplier = 4.0,
)


class AnalyticsEngine:
    """
    Holds the three fitted analytics components and the cached results.
    Equivalent to the Chronos-2 pipeline singleton in forecaster.py.
    """

    def __init__(self, config: Optional[AnalyticsConfig] = None) -> None:
        self.config = config or _DEFAULT_CFG
        self.combined_df:    Optional[pd.DataFrame] = None
        self.turnover_df:    Optional[pd.DataFrame] = None
        self.seasonality_df: Optional[pd.DataFrame] = None
        self.backorder_df:   Optional[pd.DataFrame] = None
        self._bp:            Optional[BackorderPipeline] = None

    # ──────────────────────────────────────────────────────────────────────────
    def fit(self, weekly_df: pd.DataFrame) -> "AnalyticsEngine":
        """Run all three pipelines and cache results. Called once at startup."""
        logger.info("AnalyticsEngine.fit(): starting …")

        # 1 · Turnover
        tc = TurnoverClassifier(self.config)
        self.turnover_df = tc.fit_transform(weekly_df)

        # 2 · Seasonality
        sd = SeasonalityDetector(self.config)
        self.seasonality_df = sd.fit_transform(
            weekly_df, turnover_df=self.turnover_df
        )

        # 3 · Backorder
        self._bp = BackorderPipeline(self.config)
        self._bp.train_on_kaggle(KAGGLE_CSV, evaluate=False)
        self.backorder_df = self._bp.infer_on_pharmacy(weekly_df)

        # 4 · Merge into one lookup table
        self.combined_df = (
            self.turnover_df[[
                "product_code", "item_name", "total_qty", "active_weeks",
                "total_weeks", "activity_rate", "movement_category",
                "cold_start_flag",
            ]]
            .merge(
                self.seasonality_df[[
                    "product_code", "mean_weekly_qty", "std_weekly_qty",
                    "cv", "peak_to_trough", "seasonality_label",
                ]],
                on="product_code", how="left",
            )
            .merge(
                self.backorder_df[[
                    "product_code", "backorder_risk_proba",
                    "backorder_risk_flag", "stock_cover_weeks",
                    "demand_volatility", "forecast_vs_sales_ratio",
                ]],
                on="product_code", how="left",
            )
        )

        logger.info(
            "AnalyticsEngine ready — %d products analysed.", len(self.combined_df)
        )
        return self

    # ──────────────────────────────────────────────────────────────────────────
    def get_product_result(self, product_code: str) -> dict:
        """Return the full analytics result dict for one product."""
        self._assert_fitted()
        row = self.combined_df[
            self.combined_df["product_code"] == str(product_code)
        ]
        if row.empty:
            raise ValueError(f"Product '{product_code}' not found.")

        r = row.iloc[0]
        return {
            "product_code": str(r["product_code"]),
            "item_name":    str(r["item_name"]),
            "turnover": {
                "movement_category": r["movement_category"],
                "total_qty":         float(r["total_qty"]),
                "active_weeks":      int(r["active_weeks"]),
                "total_weeks":       int(r["total_weeks"]),
                "activity_rate":     round(float(r["activity_rate"]), 4),
                "cold_start_flag":   bool(r["cold_start_flag"]),
            },
            "seasonality": {
                "seasonality_label": str(r.get("seasonality_label", "Insufficient Data")),
                "cv":                round(float(r.get("cv", 0.0)), 4),
                "mean_weekly_qty":   round(float(r.get("mean_weekly_qty", 0.0)), 4),
                "std_weekly_qty":    round(float(r.get("std_weekly_qty", 0.0)), 4),
                "peak_to_trough":    round(float(r.get("peak_to_trough", 0.0)), 4),
            },
            "backorder": {
                "backorder_risk_flag":     int(r.get("backorder_risk_flag", 0)),
                "backorder_risk_proba":    round(float(r.get("backorder_risk_proba", 0.0)), 4),
                "stock_cover_weeks":       round(float(r.get("stock_cover_weeks", 0.0)), 4),
                "demand_volatility":       round(float(r.get("demand_volatility", 0.0)), 4),
                "forecast_vs_sales_ratio": round(float(r.get("forecast_vs_sales_ratio", 0.0)), 4),
            },
        }

    # ──────────────────────────────────────────────────────────────────────────
    def get_summary(self) -> dict:
        """Aggregate KPIs across all products."""
        self._assert_fitted()
        df       = self.combined_df
        at_risk  = int((df["backorder_risk_flag"] == 1).sum())
        n        = len(df)
        return {
            "total_products":     n,
            "fast_moving":        int((df["movement_category"] == "Fast-Moving").sum()),
            "medium_moving":      int((df["movement_category"] == "Medium-Moving").sum()),
            "slow_moving":        int((df["movement_category"] == "Slow-Moving").sum()),
            "non_moving":         int((df["movement_category"] == "Non-Moving").sum()),
            "seasonal":           int((df["seasonality_label"] == "Seasonal").sum()),
            "regular":            int((df["seasonality_label"] == "Regular").sum()),
            "insufficient_data":  int((df["seasonality_label"] == "Insufficient Data").sum()),
            "at_backorder_risk":  at_risk,
            "backorder_risk_pct": round(100 * at_risk / n, 2) if n > 0 else 0.0,
        }

    # ──────────────────────────────────────────────────────────────────────────
    def _assert_fitted(self) -> None:
        if self.combined_df is None:
            raise RuntimeError("Engine not fitted. Call fit() first.")


# ── Module-level singleton (mirrors _pipeline in forecaster.py) ───────────────
_engine: Optional[AnalyticsEngine] = None


def get_engine() -> AnalyticsEngine:
    """Return the cached engine. Raises if not yet initialised."""
    if _engine is None:
        raise RuntimeError(
            "AnalyticsEngine not initialised — "
            "ensure lifespan() called init_engine() at startup."
        )
    return _engine


def init_engine(weekly_df: pd.DataFrame) -> AnalyticsEngine:
    """Fit and cache the engine. Called once from lifespan()."""
    global _engine
    _engine = AnalyticsEngine()
    _engine.fit(weekly_df)
    return _engine
