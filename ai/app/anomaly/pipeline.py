"""
src/pipeline.py
===============
Orchestrator – runs all three analytics components in sequence and merges
their outputs into a unified per-product summary DataFrame.

Usage
-----
    from src.pipeline import run_full_pipeline, PipelineResults
    from src.config import AnalyticsConfig

    results: PipelineResults = run_full_pipeline(
        weekly_df   = full,               # ['product_code','item_name','week_start','qty_sold']
        kaggle_csv  = "data/raw/kaggle_backorder.csv",
        forecast_df = chronos_output_df,  # optional Chronos-2 output
        config      = AnalyticsConfig(model_type="xgboost"),
    )

    results.turnover        # pd.DataFrame
    results.seasonality     # pd.DataFrame
    results.backorder_risk  # pd.DataFrame
    results.combined        # merged summary DataFrame
"""

from __future__ import annotations

import logging
from dataclasses import dataclass, field
from pathlib import Path
from typing import Optional

import pandas as pd

from .config import AnalyticsConfig
from .turnover import TurnoverClassifier
from .seasonality import SeasonalityDetector
from .backorder import BackorderPipeline

logger = logging.getLogger(__name__)


@dataclass
class PipelineResults:
    """Container returned by run_full_pipeline()."""
    turnover: pd.DataFrame = field(default_factory=pd.DataFrame)
    seasonality: pd.DataFrame = field(default_factory=pd.DataFrame)
    backorder_risk: pd.DataFrame = field(default_factory=pd.DataFrame)
    combined: pd.DataFrame = field(default_factory=pd.DataFrame)


def run_full_pipeline(
    weekly_df: pd.DataFrame,
    kaggle_csv: str | Path,
    forecast_df: Optional[pd.DataFrame] = None,
    config: Optional[AnalyticsConfig] = None,
    evaluate_kaggle_model: bool = True,
) -> PipelineResults:
    """
    Run Turnover → Seasonality → Backorder pipelines and return merged results.

    Parameters
    ----------
    weekly_df : pd.DataFrame
        Weekly pharmacy sales matrix.
        Required columns: ['product_code', 'item_name', 'week_start', 'qty_sold']
    kaggle_csv : str | Path
        Path to the Kaggle "Predict Product Backorders" CSV.
    forecast_df : pd.DataFrame, optional
        Chronos-2 forecast output.
        Expected columns: ['product_code', 'week_start', 'forecast_qty']
    config : AnalyticsConfig, optional
        Custom configuration; module defaults used if None.
    evaluate_kaggle_model : bool
        Whether to print Kaggle held-out metrics during training.

    Returns
    -------
    PipelineResults
        .turnover       – TurnoverClassifier output (one row per product)
        .seasonality    – SeasonalityDetector output (one row per product)
        .backorder_risk – BackorderPipeline inference output (sorted by risk)
        .combined       – Single merged DataFrame (one row per product)
    """
    cfg = config or AnalyticsConfig()

    logger.info("=" * 70)
    logger.info("INVENTORY ANALYTICS PIPELINE – START")
    logger.info("=" * 70)

    # ── 1. Turnover ───────────────────────────────────────────────────────────
    logger.info("[1/3] Turnover Classification")
    tc = TurnoverClassifier(cfg)
    turnover_df = tc.fit_transform(weekly_df)

    # ── 2. Seasonality ────────────────────────────────────────────────────────
    logger.info("[2/3] Seasonality Detection")
    sd = SeasonalityDetector(cfg)
    seasonality_df = sd.fit_transform(weekly_df, turnover_df=turnover_df)

    # ── 3. Backorder / Anomaly ────────────────────────────────────────────────
    logger.info("[3/3] Backorder & Anomaly ML Pipeline")
    bp = BackorderPipeline(cfg)
    bp.train_on_kaggle(kaggle_csv, evaluate=evaluate_kaggle_model)
    backorder_df = bp.infer_on_pharmacy(weekly_df, forecast_df=forecast_df)

    # ── Merge ─────────────────────────────────────────────────────────────────
    logger.info("Merging pipeline outputs …")
    combined = (
        turnover_df[[
            "product_code", "item_name", "total_qty", "active_weeks",
            "activity_rate", "movement_category", "cold_start_flag",
        ]]
        .merge(
            seasonality_df[[
                "product_code", "mean_weekly_qty", "cv",
                "peak_to_trough", "seasonality_label",
            ]],
            on="product_code", how="left",
        )
        .merge(
            backorder_df[[
                "product_code", "backorder_risk_proba", "backorder_risk_flag",
                "stock_cover_weeks", "demand_volatility", "forecast_vs_sales_ratio",
            ]],
            on="product_code", how="left",
        )
    )

    logger.info("=" * 70)
    logger.info("PIPELINE COMPLETE – %d products analysed", len(combined))
    logger.info("=" * 70)

    return PipelineResults(
        turnover=turnover_df,
        seasonality=seasonality_df,
        backorder_risk=backorder_df,
        combined=combined,
    )