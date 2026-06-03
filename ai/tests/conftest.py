"""
Shared pytest fixtures for the pharmacy unified AI service test suite.

Strategy
────────
The real service wires together heavy dependencies at startup:
    1. Pandas preprocessing over an Excel sheet (~400 MB of in-memory data).
    2. The HuggingFace Chronos-2 forecaster pipeline (~456 MB weights).
    3. PostgreSQL database connection & Fuzzy-TOPSIS pipeline cache.

None of these are under test here — we're testing the controller
(routing + validation + response-shape) logic. We therefore:

    • Monkey-patch `app.routers.forecast.get_preprocessed` / `get_product_series`
      / `get_product_info` / `get_all_products` / `forecast_product` with tiny stubs.
    • Replace the FastAPI `lifespan` so no real model/data/cache is loaded
      when the TestClient instantiates the app.

Every test must go through `client()` — that's the entry point.
"""
from __future__ import annotations

from contextlib import asynccontextmanager
from typing import Any
import math

import numpy as np
import pandas as pd
import pytest
from fastapi.testclient import TestClient

# ---------------------------------------------------------------------------
# A tiny synthetic pharmacy dataset shared by every test.
# Two products (S3 has enough history, S_SHORT has only 2 weeks — used to
# prove the 422 branch works).
# ---------------------------------------------------------------------------

_MOCK_ROWS = [
    # S3 — 8 weeks of decent history
    {"product_code": "S3", "item_name": "سرنجة 3سم ماسكو", "week": f"2024-W{i:02d}", "qty": 10 + i}
    for i in range(1, 9)
] + [
    # S_SHORT — only 2 weeks, should be rejected with 422
    {"product_code": "S_SHORT", "item_name": "Short-history test",
     "week": "2024-W01", "qty": 5.0},
    {"product_code": "S_SHORT", "item_name": "Short-history test",
     "week": "2024-W02", "qty": 7.0},
]
_MOCK_FRAME = pd.DataFrame(_MOCK_ROWS)


def _get_preprocessed_stub() -> pd.DataFrame:
    """Return the mock frame — replaces app.routers.forecast.get_preprocessed."""
    return _MOCK_FRAME


def _get_all_products_stub(_: pd.DataFrame) -> list[dict[str, str]]:
    return [
        {"product_code": "S3",      "item_name": "سرنجة 3سم ماسكو"},
        {"product_code": "S_SHORT", "item_name": "Short-history test"},
    ]


def _get_product_info_stub(code: str, _: pd.DataFrame) -> dict[str, Any]:
    if code == "S3":
        return {
            "product_code":    "S3",
            "item_name":       "سرنجة 3سم ماسكو",
            "total_weeks":     8,
            "avg_weekly_qty":  14.5,
            "max_weekly_qty":  18.0,
            "total_qty_sold":  116.0,
            "first_sale_week": "2024-W01",
            "last_sale_week":  "2024-W08",
        }
    if code == "S_SHORT":
        return {
            "product_code":    "S_SHORT",
            "item_name":       "Short-history test",
            "total_weeks":     2,
            "avg_weekly_qty":  6.0,
            "max_weekly_qty":  7.0,
            "total_qty_sold":  12.0,
            "first_sale_week": "2024-W01",
            "last_sale_week":  "2024-W02",
        }
    raise ValueError(f"Product not found: {code}")


def _get_product_series_stub(code: str, _: pd.DataFrame) -> pd.Series:
    if code == "S3":
        return pd.Series([10, 11, 12, 13, 14, 15, 16, 17], dtype=float)
    if code == "S_SHORT":
        return pd.Series([5.0, 7.0], dtype=float)
    raise ValueError(f"Product not found: {code}")


def _forecast_product_stub(*, history: np.ndarray,
                           prediction_length: int,
                           safety_stock_weeks: float,
                           current_stock: float) -> dict[str, Any]:
    """Deterministic stub — no real model invocation."""
    base = float(history.mean()) if len(history) else 0.0
    forecast_values = [base for _ in range(prediction_length)]
    total_forecast  = sum(forecast_values)
    safety_stock    = safety_stock_weeks * base
    return {
        "weeks":              list(range(1, prediction_length + 1)),
        "forecast":           forecast_values,
        "lower_80":           [base * 0.9] * prediction_length,
        "upper_80":           [base * 1.1] * prediction_length,
        "lower_95":           [base * 0.8] * prediction_length,
        "upper_95":           [base * 1.2] * prediction_length,
        "total_forecast":     total_forecast,
        "safety_stock":       safety_stock,
        "current_stock":      current_stock,
        "recommended_order":  int(math.ceil(max(0.0, total_forecast + safety_stock - current_stock))),
    }


@pytest.fixture
def client(monkeypatch) -> TestClient:
    """
    Build a FastAPI TestClient with all heavy dependencies stubbed.
    Replaces the startup lifespan so no model / Excel load is attempted.
    """
    # Patch BEFORE importing the app so routers pick up the stubs.
    from app.routers import forecast as forecast_router
    from app import main as main_module

    monkeypatch.setattr(forecast_router, "get_preprocessed",   _get_preprocessed_stub)
    monkeypatch.setattr(forecast_router, "get_all_products",   _get_all_products_stub)
    monkeypatch.setattr(forecast_router, "get_product_info",   _get_product_info_stub)
    monkeypatch.setattr(forecast_router, "get_product_series", _get_product_series_stub)
    monkeypatch.setattr(forecast_router, "forecast_product",   _forecast_product_stub)
    monkeypatch.setattr(main_module, "get_preprocessed", _get_preprocessed_stub)

    # Neutralise startup (skip model/data warmup).
    @asynccontextmanager
    async def _noop_lifespan(_app):
        yield

    # Rebuild the FastAPI app with the neutralized lifespan.
    monkeypatch.setattr(main_module.app.router, "lifespan_context", _noop_lifespan)

    return TestClient(main_module.app)
