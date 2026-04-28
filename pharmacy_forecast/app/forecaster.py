"""
forecaster.py
─────────────
Chronos-2 model wrapper.

• Loads the model ONCE at startup (CPU by default; GPU auto-detected).
• Accepts a 1-D numpy history array + forecast parameters.
• Returns per-week point forecast, 80 % & 95 % confidence intervals,
  and a recommended order quantity.

Reorder formula
───────────────
    safety_stock     = safety_stock_weeks × trailing_8w_avg
    recommended_order = max(0,  Σ forecast  +  safety_stock  -  current_stock)
"""

import logging
import os

import numpy as np
import torch
from dotenv import load_dotenv

logger = logging.getLogger(__name__)
load_dotenv()

# ── Model singleton ────────────────────────────────────────────────────────────
_pipeline = None
# Pinned HuggingFace snapshot revision (override via env if needed).
MODEL_REVISION = os.getenv("CHRONOS_MODEL_REVISION", "6f7f9a7f40f36cc7b0ddfce0a6f5166d536c4ed7")


def get_pipeline():
    global _pipeline
    if _pipeline is None:
        from chronos import BaseChronosPipeline   # lazy import – only at runtime

        model_name = os.getenv("CHRONOS_MODEL_SOURCE", "amazon/chronos-2")
        device = "cuda" if torch.cuda.is_available() else "cpu"
        logger.info("Loading Chronos-2 from %s on %s …", model_name, device)

        _pipeline = BaseChronosPipeline.from_pretrained(
            model_name,
            revision=MODEL_REVISION,
            trust_remote_code=True,
            device_map=device,
            torch_dtype=torch.float32,   # float32 is safer / required on CPU
        )
        logger.info("Chronos-2 ready.")
    return _pipeline


# ── Core forecast ──────────────────────────────────────────────────────────────
def forecast_product(
    history: np.ndarray,
    prediction_length: int     = 4,
    safety_stock_weeks: float  = 1.0,
    current_stock: float       = 0.0,
) -> dict:
    """
    Parameters
    ──────────
    history            : 1-D float32 array of weekly sales (oldest → newest)
    prediction_length  : weeks to forecast ahead  (1 – 26)
    safety_stock_weeks : buffer = N × trailing-8-week average demand
    current_stock      : units already on hand

    Returns
    ───────
    {
        "weeks"             : [1, 2, …, N],
        "forecast"          : [float, …],        # point estimate (median)
        "lower_80"          : [float, …],        # 10th pctl
        "upper_80"          : [float, …],        # 90th pctl
        "lower_95"          : [float, …],        # 2.5th pctl
        "upper_95"          : [float, …],        # 97.5th pctl
        "total_forecast"    : float,
        "safety_stock"      : float,
        "current_stock"     : float,
        "recommended_order" : float,
    }
    """
    pipeline = get_pipeline()

    # shape expected by predict_quantiles: (batch, variates, time)
    context = (
        torch.tensor(history, dtype=torch.float32)
        .unsqueeze(0)   # batch dim
        .unsqueeze(0)   # variate dim
    )

    quantile_levels = [0.025, 0.10, 0.50, 0.90, 0.975]

    quantiles, _ = pipeline.predict_quantiles(
        context,
        prediction_length=prediction_length,
        quantile_levels=quantile_levels,
    )

    # quantiles[0]: (variates=1, prediction_length, n_quantiles)
    q = quantiles[0].squeeze(0).cpu().numpy()   # (T, 5)
    if not np.isfinite(q).all():
        raise ValueError("Forecast output contains NaN/Inf values; refusing to continue.")
    q = np.clip(q, 0, None)                     # demand cannot be negative

    idx = {v: i for i, v in enumerate(quantile_levels)}
    point   = q[:, idx[0.50]]
    lo_80   = q[:, idx[0.10]]
    hi_80   = q[:, idx[0.90]]
    lo_95   = q[:, idx[0.025]]
    hi_95   = q[:, idx[0.975]]

    total_forecast   = float(point.sum())
    trailing_avg     = float(history[-min(8, len(history)):].mean())
    safety_stock     = round(trailing_avg * safety_stock_weeks, 2)
    recommended_order = max(0.0, total_forecast + safety_stock - current_stock)

    return {
        "weeks":              list(range(1, prediction_length + 1)),
        "forecast":           [round(float(v), 2) for v in point],
        "lower_80":           [round(float(v), 2) for v in lo_80],
        "upper_80":           [round(float(v), 2) for v in hi_80],
        "lower_95":           [round(float(v), 2) for v in lo_95],
        "upper_95":           [round(float(v), 2) for v in hi_95],
        "total_forecast":     round(total_forecast, 2),
        "safety_stock":       safety_stock,
        "current_stock":      current_stock,
        "recommended_order":  round(recommended_order, 2),
    }
