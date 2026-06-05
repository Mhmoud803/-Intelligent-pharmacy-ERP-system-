"""schemas.py — Pydantic request/response models for the Anomaly Detection API."""

from typing import Literal, Optional
from pydantic import BaseModel, Field


# ── Requests ──────────────────────────────────────────────────────────────────
class AnalyticsRequest(BaseModel):
    product_code: str = Field(..., example="12345")

    model_config = {
        "json_schema_extra": {
            "example": {"product_code": "12345"}
        }
    }


class BackorderRequest(BaseModel):
    product_code: str = Field(..., example="12345")


# ── Sub-response models ────────────────────────────────────────────────────────
class TurnoverResult(BaseModel):
    movement_category: Literal["Fast-Moving", "Medium-Moving", "Slow-Moving", "Non-Moving"]
    total_qty:         float
    active_weeks:      int
    total_weeks:       int
    activity_rate:     float
    cold_start_flag:   bool


class SeasonalityResult(BaseModel):
    seasonality_label: Literal["Seasonal", "Regular", "Insufficient Data"]
    cv:                float
    mean_weekly_qty:   float
    std_weekly_qty:    float
    peak_to_trough:    float


class BackorderResult(BaseModel):
    backorder_risk_flag:     int   = Field(..., description="1 = at risk, 0 = safe")
    backorder_risk_proba:    float = Field(..., description="Probability 0.0–1.0")
    stock_cover_weeks:       float
    demand_volatility:       float
    forecast_vs_sales_ratio: float


# ── Top-level responses ────────────────────────────────────────────────────────
class ProductAnalyticsResponse(BaseModel):
    """Full analytics result for one product — all three components."""
    product_code: str
    item_name:    str
    turnover:     TurnoverResult
    seasonality:  SeasonalityResult
    backorder:    BackorderResult


class ProductItem(BaseModel):
    product_code: str
    item_name:    str


class ProductListResponse(BaseModel):
    total:    int
    products: list[ProductItem]


class ProductDetailResponse(BaseModel):
    product_code:         str
    item_name:            str
    total_weeks:          int
    active_weeks:         int
    activity_rate:        float
    is_intermittent:      bool
    avg_weekly_qty:       float
    max_weekly_qty:       float
    total_qty_sold:       float
    first_sale_week:      str
    last_sale_week:       str
    movement_category:    str
    seasonality_label:    str
    backorder_risk_flag:  int
    backorder_risk_proba: float


class SummaryResponse(BaseModel):
    total_products:     int
    fast_moving:        int
    medium_moving:      int
    slow_moving:        int
    non_moving:         int
    seasonal:           int
    regular:            int
    insufficient_data:  int
    at_backorder_risk:  int
    backorder_risk_pct: float


class HealthResponse(BaseModel):
    status:               str
    model:                str
    products:             int
    kaggle_model_trained: bool
