"""
src/seasonality.py
==================
Component 2 – Seasonality Detector.

Detects per-SKU demand seasonality using a multi-signal approach:

  Signal 1 – Coefficient of Variation (CV = std / mean)
      High CV → volatile / seasonal demand.
      Guard: low-volume items apply a stricter noise ceiling so that sparse
      purchase patterns (e.g., 1 unit one week, 0 the next) don't get
      incorrectly flagged as Seasonal.

  Signal 2 – Peak-to-Trough Ratio
      max_weekly_sales / mean_weekly_sales (positive weeks only).
      Very high ratios reinforce the seasonal signal.

Final Labels
------------
  Seasonal          – CV threshold met, enough history, not noise.
  Regular           – Stable, low-CV demand.
  Insufficient Data – Cold-start or too few active weeks to decide.
"""

from __future__ import annotations

import logging
from typing import Dict, List, Optional

import numpy as np
import pandas as pd

from .config import AnalyticsConfig

logger = logging.getLogger(__name__)


class SeasonalityDetector:
    """
    Detect demand seasonality per SKU.

    Parameters
    ----------
    config : AnalyticsConfig, optional
        Shared configuration object.
    """

    def __init__(self, config: Optional[AnalyticsConfig] = None) -> None:
        self.config = config or AnalyticsConfig()

    # ──────────────────────────────────────────────────────────────────────────
    def fit_transform(
        self,
        weekly_df: pd.DataFrame,
        turnover_df: Optional[pd.DataFrame] = None,
    ) -> pd.DataFrame:
        """
        Run seasonality detection on all products.

        Parameters
        ----------
        weekly_df : pd.DataFrame
            Columns: ['product_code', 'week_start', 'qty_sold']
        turnover_df : pd.DataFrame, optional
            Output of TurnoverClassifier.fit_transform().
            Used to suppress noise flags on Slow / Non-Moving products.

        Returns
        -------
        pd.DataFrame
            One row per product with columns:
            product_code, mean_weekly_qty, std_weekly_qty, cv,
            peak_to_trough, active_weeks, seasonality_label
        """
        n_products = weekly_df["product_code"].nunique()
        logger.info("SeasonalityDetector: analysing %d products …", n_products)

        all_weeks = sorted(weekly_df["week_start"].unique())

        # Build movement-category lookup for noise suppression
        category_map: Dict = {}
        if turnover_df is not None and "movement_category" in turnover_df.columns:
            category_map = (
                turnover_df.set_index("product_code")["movement_category"].to_dict()
            )

        results: List[Dict] = []
        for product, group in weekly_df.groupby("product_code"):
            series = (
                group.set_index("week_start")["qty_sold"]
                .reindex(all_weeks, fill_value=0.0)
                .sort_index()
            )
            record = self._analyse_product(
                product_code=product,
                series=series,
                movement_cat=category_map.get(product, "Unknown"),
            )
            results.append(record)

        result_df = pd.DataFrame(results)
        logger.info(
            "  Distribution: %s",
            result_df["seasonality_label"].value_counts().to_dict(),
        )
        return result_df

    # ──────────────────────────────────────────────────────────────────────────
    def _analyse_product(
        self,
        product_code: str,
        series: pd.Series,
        movement_cat: str,
    ) -> Dict:
        active_weeks = int((series > 0).sum())
        base: Dict = {
            "product_code": product_code,
            "mean_weekly_qty": 0.0,
            "std_weekly_qty": 0.0,
            "cv": 0.0,
            "peak_to_trough": 0.0,
            "active_weeks": active_weeks,
            "seasonality_label": "Insufficient Data",
        }

        # Guard: not enough history
        if active_weeks < self.config.min_active_weeks_seasonal:
            return base

        mean_qty = series.mean()
        std_qty = series.std(ddof=1) if len(series) > 1 else 0.0

        base["mean_weekly_qty"] = round(float(mean_qty), 4)
        base["std_weekly_qty"] = round(float(std_qty), 4)

        # Guard: zero variance → perfectly regular
        if mean_qty == 0 or std_qty == 0:
            base["seasonality_label"] = "Regular"
            return base

        cv = std_qty / mean_qty
        base["cv"] = round(float(cv), 4)

        # Peak-to-trough (positive weeks only to avoid 0-division)
        positive = series[series > 0]
        ptr = float(positive.max() / positive.mean()) if len(positive) > 0 else 1.0
        base["peak_to_trough"] = round(ptr, 4)

        base["seasonality_label"] = self._classify_seasonality(
            cv=cv, mean_qty=mean_qty, movement_cat=movement_cat
        )
        return base

    # ──────────────────────────────────────────────────────────────────────────
    def _classify_seasonality(
        self, cv: float, mean_qty: float, movement_cat: str
    ) -> str:
        is_low_volume = (
            movement_cat in ("Slow-Moving", "Non-Moving") or mean_qty < 1.0
        )
        if is_low_volume:
            # Stricter threshold to suppress noise on sparse items
            return "Seasonal" if cv >= self.config.cv_noise_max else "Regular"
        return "Seasonal" if cv >= self.config.cv_seasonal_min else "Regular"