"""
src/turnover.py
===============
Component 1 – Turnover Rate Classifier.

Classifies each pharmacy SKU into a movement category based on:
  - Total Sales Volume  : cumulative units sold across the full observation window.
  - Temporal Activity   : fraction of weeks in which the product had any sales.

Movement Categories
-------------------
  Fast-Moving   – High volume AND high activity rate.
  Medium-Moving – Moderate volume or activity.
  Slow-Moving   – Low volume; purchased occasionally or Cold-Start products.
  Non-Moving    – Zero sales across the entire observation window.
"""

from __future__ import annotations

import logging
from typing import Dict, List, Optional

import pandas as pd

from .config import AnalyticsConfig

logger = logging.getLogger(__name__)


class TurnoverClassifier:
    """
    Classify SKUs into movement categories using a dual-signal approach
    (volume percentile + temporal activity rate).

    Parameters
    ----------
    config : AnalyticsConfig, optional
        Shared configuration object. Defaults are used if not provided.
    """

    CATEGORY_ORDER: List[str] = [
        "Fast-Moving", "Medium-Moving", "Slow-Moving", "Non-Moving"
    ]

    def __init__(self, config: Optional[AnalyticsConfig] = None) -> None:
        self.config = config or AnalyticsConfig()
        self._thresholds: Dict[str, float] = {}

    # ──────────────────────────────────────────────────────────────────────────
    def fit_transform(self, weekly_df: pd.DataFrame) -> pd.DataFrame:
        """
        Compute movement categories for every product in *weekly_df*.

        Parameters
        ----------
        weekly_df : pd.DataFrame
            Columns required: ['product_code', 'week_start', 'qty_sold']
            Optional column : 'item_name'

        Returns
        -------
        pd.DataFrame
            One row per product with columns:
            product_code, item_name, total_qty, active_weeks, total_weeks,
            activity_rate, movement_category, cold_start_flag
        """
        logger.info(
            "TurnoverClassifier: aggregating %d weekly rows …", len(weekly_df)
        )
        df = _validate_columns(weekly_df, ["product_code", "week_start", "qty_sold"])
        total_weeks: int = df["week_start"].nunique()
        logger.info("  Observation window: %d weeks", total_weeks)

        # ── Aggregate per product ────────────────────────────────────────────
        has_name = "item_name" in df.columns
        agg = (
            df.groupby("product_code")
            .agg(
                item_name=("item_name", "first") if has_name
                          else ("product_code", "first"),
                total_qty=("qty_sold", "sum"),
                active_weeks=("qty_sold", lambda s: (s > 0).sum()),
            )
            .reset_index()
        )
        agg["total_weeks"] = total_weeks
        agg["activity_rate"] = agg["active_weeks"] / agg["total_weeks"].clip(lower=1)

        # ── Cold-start flag ──────────────────────────────────────────────────
        agg["cold_start_flag"] = agg["active_weeks"] < self.config.min_weeks_history

        # ── Volume thresholds (exclude cold-start & zero-sales) ──────────────
        valid_mask = ~agg["cold_start_flag"] & (agg["total_qty"] > 0)
        valid_qty = agg.loc[valid_mask, "total_qty"]

        if valid_qty.empty:
            logger.warning(
                "No valid products found for threshold computation — "
                "all labelled Non-Moving."
            )
            agg["movement_category"] = "Non-Moving"
            return agg

        fast_vol = valid_qty.quantile(self.config.fast_volume_pct)
        slow_vol = valid_qty.quantile(self.config.slow_volume_pct)
        self._thresholds = {
            "fast_volume": fast_vol,
            "slow_volume": slow_vol,
            "fast_activity": self.config.fast_activity_pct,
        }
        logger.info(
            "  Thresholds → Fast ≥ %.1f units | Slow ≤ %.1f units | "
            "Activity ≥ %.0f%% for Fast-Moving",
            fast_vol, slow_vol, self.config.fast_activity_pct * 100,
        )

        # ── Classify ─────────────────────────────────────────────────────────
        agg["movement_category"] = agg.apply(
            self._classify_row, axis=1,
            fast_vol=fast_vol, slow_vol=slow_vol,
        )

        logger.info(
            "  Distribution: %s",
            agg["movement_category"].value_counts().to_dict(),
        )
        return agg

    # ──────────────────────────────────────────────────────────────────────────
    def _classify_row(
        self, row: pd.Series, fast_vol: float, slow_vol: float
    ) -> str:
        if row["total_qty"] == 0:
            return "Non-Moving"
        if row["cold_start_flag"]:
            return "Slow-Moving"
        if (
            row["total_qty"] >= fast_vol
            and row["activity_rate"] >= self.config.fast_activity_pct
        ):
            return "Fast-Moving"
        if row["total_qty"] <= slow_vol:
            return "Slow-Moving"
        return "Medium-Moving"

    @property
    def thresholds(self) -> Dict[str, float]:
        """Return the volume / activity thresholds computed during fit_transform."""
        return self._thresholds


# ── Helpers ───────────────────────────────────────────────────────────────────
def _validate_columns(df: pd.DataFrame, required: List[str]) -> pd.DataFrame:
    missing = [c for c in required if c not in df.columns]
    if missing:
        raise ValueError(f"Missing required columns: {missing}")
    return df.copy()