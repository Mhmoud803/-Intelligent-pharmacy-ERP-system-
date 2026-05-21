"""
Unit tests for the FastAPI endpoints in app/main.py.

All external dependencies (preprocessed dataset, Chronos-2 pipeline) are
mocked by the `client` fixture in conftest.py — so these tests run in
well under one second and require no model weights / Excel files.

Endpoints covered:
    • GET  /health
    • GET  /api/v1/products
    • GET  /api/v1/products/{product_code}
    • POST /api/v1/forecast
    • POST /api/v1/cache/refresh
"""
from __future__ import annotations

from unittest.mock import patch

import pytest

# ---------------------------------------------------------------------------
# /health
# ---------------------------------------------------------------------------


def test_health_returns_ok_and_chronos_model_name(client):
    resp = client.get("/health")

    assert resp.status_code == 200
    body = resp.json()
    assert body["status"] == "ok"
    assert body["model"] == "amazon/chronos-2"
    # Mock dataset has 2 distinct product codes.
    assert body["products"] == 2
    assert body["data_rows"] == 10  # 8 + 2 rows from conftest


# ---------------------------------------------------------------------------
# /api/v1/products
# ---------------------------------------------------------------------------


def test_list_products_returns_total_and_items(client):
    resp = client.get("/api/v1/products")

    assert resp.status_code == 200
    body = resp.json()
    assert body["total"] == 2
    codes = [p["product_code"] for p in body["products"]]
    assert set(codes) == {"S3", "S_SHORT"}

    # Arabic name should round-trip through UTF-8 JSON.
    arabic_entry = next(p for p in body["products"] if p["product_code"] == "S3")
    assert "سرنجة" in arabic_entry["item_name"]


# ---------------------------------------------------------------------------
# /api/v1/products/{code}
# ---------------------------------------------------------------------------


def test_product_detail_returns_stats_for_existing_product(client):
    resp = client.get("/api/v1/products/S3")

    assert resp.status_code == 200
    body = resp.json()
    assert body["product_code"] == "S3"
    assert body["total_weeks"] == 8
    assert body["avg_weekly_qty"] == pytest.approx(14.5)
    assert body["first_sale_week"] == "2024-W01"


def test_product_detail_returns_404_when_code_unknown(client):
    resp = client.get("/api/v1/products/UNKNOWN")

    assert resp.status_code == 404
    assert "not found" in resp.json()["detail"].lower() or "UNKNOWN" in resp.json()["detail"]


# ---------------------------------------------------------------------------
# /api/v1/forecast
# ---------------------------------------------------------------------------


def test_forecast_happy_path_returns_full_payload(client):
    resp = client.post("/api/v1/forecast", json={
        "product_code":        "S3",
        "weeks_ahead":         4,
        "current_stock":       10.0,
        "safety_stock_weeks":  1.0,
    })

    assert resp.status_code == 200
    body = resp.json()
    assert body["product_code"] == "S3"
    assert body["item_name"]    == "سرنجة 3سم ماسكو"
    assert len(body["weeks_forecast"]) == 4
    # Each week must expose the 6 confidence fields (sanity).
    for wk in body["weeks_forecast"]:
        assert {"week", "forecast", "lower_80", "upper_80", "lower_95", "upper_95"} \
            <= set(wk.keys())
    # recommended_order = total_forecast + safety_stock - current_stock (>=0)
    assert body["recommended_order"] >= 0
    assert body["current_stock"]    == 10.0
    assert body["history_weeks"]    == 8


def test_forecast_returns_404_for_unknown_product(client):
    resp = client.post("/api/v1/forecast", json={
        "product_code":        "UNKNOWN",
        "weeks_ahead":         4,
        "current_stock":       10.0,
        "safety_stock_weeks":  1.0,
    })
    assert resp.status_code == 404


def test_forecast_returns_422_when_history_too_short(client):
    resp = client.post("/api/v1/forecast", json={
        "product_code":        "S_SHORT",
        "weeks_ahead":         4,
        "current_stock":       10.0,
        "safety_stock_weeks":  1.0,
    })
    assert resp.status_code == 422
    detail = resp.json()["detail"]
    # Route-level raise with a string detail carries guard-clause message.
    assert "4 weeks" in detail or "only" in detail


def test_forecast_rejects_weeks_ahead_out_of_range(client):
    # weeks_ahead must be 1..26 per Pydantic constraints.
    resp = client.post("/api/v1/forecast", json={
        "product_code":        "S3",
        "weeks_ahead":         100,
        "current_stock":       10.0,
        "safety_stock_weeks":  1.0,
    })
    assert resp.status_code == 422


def test_forecast_rejects_negative_stock(client):
    resp = client.post("/api/v1/forecast", json={
        "product_code":        "S3",
        "weeks_ahead":         4,
        "current_stock":       -5,
        "safety_stock_weeks":  1.0,
    })
    assert resp.status_code == 422


def test_forecast_uses_defaults_when_optional_fields_missing(client):
    # Only the required field present — defaults kick in.
    resp = client.post("/api/v1/forecast", json={"product_code": "S3"})

    assert resp.status_code == 200
    body = resp.json()
    # Default weeks_ahead=4, current_stock=0 → weeks_forecast length = 4
    assert len(body["weeks_forecast"]) == 4
    assert body["current_stock"] == 0.0


def test_forecast_returns_422_when_history_contains_nan(client, monkeypatch):
    # Replace the series stub with a NaN-polluted one to exercise the guard.
    import numpy as np
    import pandas as pd
    from app.routers import forecast as forecast_router

    def _bad_series(_code, _full):
        return pd.Series([1, 2, np.nan, 4], dtype=float)

    monkeypatch.setattr(forecast_router, "get_product_series", _bad_series)

    resp = client.post("/api/v1/forecast", json={
        "product_code":        "S3",
        "weeks_ahead":         4,
        "current_stock":       10.0,
        "safety_stock_weeks":  1.0,
    })
    assert resp.status_code == 422
    assert "invalid numeric history" in resp.json()["detail"]


# ---------------------------------------------------------------------------
# /api/v1/cache/refresh
# ---------------------------------------------------------------------------


def test_cache_refresh_invokes_clear_preprocessed_cache(client):
    with patch("app.routers.forecast.clear_preprocessed_cache") as mock_clear:
        resp = client.post("/api/v1/cache/refresh")

        assert resp.status_code == 200
        body = resp.json()
        assert body["status"] == "ok"
        assert "cleared" in body["message"].lower()
        mock_clear.assert_called_once()


# ---------------------------------------------------------------------------
# Validation probes
# ---------------------------------------------------------------------------


@pytest.mark.parametrize("field,value", [
    ("weeks_ahead",        0),     # < 1
    ("weeks_ahead",        27),    # > 26
    ("safety_stock_weeks", -1),    # < 0
    ("safety_stock_weeks", 9),     # > 8
])
def test_forecast_validation_boundaries(client, field, value):
    payload = {
        "product_code":        "S3",
        "weeks_ahead":         4,
        "current_stock":       0.0,
        "safety_stock_weeks":  1.0,
    }
    payload[field] = value
    resp = client.post("/api/v1/forecast", json=payload)
    assert resp.status_code == 422
