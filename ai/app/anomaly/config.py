"""
src/config.py
=============
Centralised configuration dataclass for all three inventory analytics pipelines.
Modify the defaults here or pass a custom AnalyticsConfig instance at runtime.
"""

from __future__ import annotations
from dataclasses import dataclass


@dataclass
class AnalyticsConfig:
    """
    Shared configuration for TurnoverClassifier, SeasonalityDetector,
    and BackorderPipeline.

    Turnover thresholds
    -------------------
    fast_activity_pct   : Min fraction of weeks with non-zero sales → Fast-Moving.
    fast_volume_pct     : Top-N% volume percentile threshold for Fast-Moving.
    slow_volume_pct     : Bottom-N% volume percentile threshold for Slow-Moving.
    min_weeks_history   : Products with fewer active weeks → Cold-Start flag.

    Seasonality thresholds
    ----------------------
    cv_seasonal_min           : CV ≥ this → Seasonal (normal-volume items).
    cv_noise_max              : CV threshold for low-volume noise suppression.
    min_active_weeks_seasonal : Min active weeks required to compute seasonality.
    rolling_window            : Window (weeks) for rolling statistics.

    Backorder model
    ---------------
    model_type                       : 'xgboost' | 'lightgbm' | 'random_forest'
    test_size                        : Held-out fraction for Kaggle evaluation.
    risk_threshold                   : Probability cut-off → backorder flag = 1.
    default_lead_time                : Assumed supplier lead time in weeks.
    default_national_inv_multiplier  : Proxy multiplier for current stock level.
    """

    # ── Turnover ──────────────────────────────────────────────────────────────
    fast_activity_pct: float = 0.60
    fast_volume_pct: float = 0.75
    slow_volume_pct: float = 0.25
    min_weeks_history: int = 4

    # ── Seasonality ───────────────────────────────────────────────────────────
    cv_seasonal_min: float = 0.50
    cv_noise_max: float = 1.20
    min_active_weeks_seasonal: int = 8
    rolling_window: int = 4

    # ── Backorder model ───────────────────────────────────────────────────────
    model_type: str = "xgboost"
    test_size: float = 0.20
    risk_threshold: float = 0.40
    default_lead_time: float = 2.0
    default_national_inv_multiplier: float = 4.0