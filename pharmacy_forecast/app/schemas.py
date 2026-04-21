"""
schemas.py
──────────
All Pydantic request / response models.
Imported by main.py and referenced in the OpenAPI spec.
"""

from pydantic import BaseModel, Field


# ── Request ────────────────────────────────────────────────────────────────────
class ForecastRequest(BaseModel):
    product_code: str = Field(
        ...,
        description="Product code as stored in the ERP system (e.g. 'S3', '20039').",
        examples=["S3"],
    )
    weeks_ahead: int = Field(
        4,
        ge=1, le=26,
        description="Number of future weeks to forecast (1 – 26).",
        examples=[4],
    )
    current_stock: float = Field(
        0.0,
        ge=0,
        description="Units currently on hand in the warehouse.",
        examples=[10.0],
    )
    safety_stock_weeks: float = Field(
        1.0,
        ge=0, le=8,
        description=(
            "Safety-stock buffer expressed as N weeks of average demand. "
            "Recommended order = Σ forecast + (N × avg_weekly_demand) − current_stock."
        ),
        examples=[1.0],
    )

    model_config = {
        "json_schema_extra": {
            "example": {
                "product_code":      "S3",
                "weeks_ahead":       4,
                "current_stock":     10.0,
                "safety_stock_weeks": 1.0,
            }
        }
    }


# ── Sub-models ─────────────────────────────────────────────────────────────────
class WeekForecast(BaseModel):
    week:     int   = Field(..., description="Week index (1 = next week, 2 = week after, …)")
    forecast: float = Field(..., description="Point estimate (median) for this week.")
    lower_80: float = Field(..., description="Lower bound of the 80 % confidence interval.")
    upper_80: float = Field(..., description="Upper bound of the 80 % confidence interval.")
    lower_95: float = Field(..., description="Lower bound of the 95 % confidence interval.")
    upper_95: float = Field(..., description="Upper bound of the 95 % confidence interval.")


# ── Forecast response ──────────────────────────────────────────────────────────
class ForecastResponse(BaseModel):
    product_code:     str  = Field(..., description="ERP product code echoed back.")
    item_name:        str  = Field(..., description="Human-readable product name (Arabic).")
    weeks_forecast:   list[WeekForecast]

    # Aggregated numbers
    total_forecast:    float = Field(..., description="Sum of point forecasts over the whole horizon.")
    safety_stock:      float = Field(..., description="Computed safety stock buffer (units).")
    current_stock:     float = Field(..., description="Current stock echoed back.")
    recommended_order: float = Field(
        ...,
        description=(
            "Units to order now.  "
            "= max(0, total_forecast + safety_stock − current_stock)."
        ),
    )

    # Context metadata
    history_weeks:     int   = Field(..., description="Number of historical weeks used.")
    avg_weekly_demand: float = Field(..., description="Mean weekly demand over full history.")

    model_config = {
        "json_schema_extra": {
            "example": {
                "product_code": "S3",
                "item_name":    "سرنجة 3سم ماسكو",
                "weeks_forecast": [
                    {"week": 1, "forecast": 32.5, "lower_80": 24.0, "upper_80": 41.0, "lower_95": 18.0, "upper_95": 48.0},
                    {"week": 2, "forecast": 28.0, "lower_80": 20.0, "upper_80": 36.0, "lower_95": 15.0, "upper_95": 43.0},
                    {"week": 3, "forecast": 30.0, "lower_80": 22.0, "upper_80": 38.0, "lower_95": 16.0, "upper_95": 45.0},
                    {"week": 4, "forecast": 27.0, "lower_80": 19.0, "upper_80": 35.0, "lower_95": 13.0, "upper_95": 41.0},
                ],
                "total_forecast":    117.5,
                "safety_stock":      30.0,
                "current_stock":     10.0,
                "recommended_order": 137.5,
                "history_weeks":     26,
                "avg_weekly_demand": 30.0,
            }
        }
    }


# ── Product list response ──────────────────────────────────────────────────────
class ProductItem(BaseModel):
    product_code: str
    item_name:    str


class ProductListResponse(BaseModel):
    total:    int
    products: list[ProductItem]


# ── Product detail response ────────────────────────────────────────────────────
class ProductDetailResponse(BaseModel):
    product_code:    str
    item_name:       str
    total_weeks:     int
    avg_weekly_qty:  float
    max_weekly_qty:  float
    total_qty_sold:  float
    first_sale_week: str
    last_sale_week:  str


# ── Health ─────────────────────────────────────────────────────────────────────
class HealthResponse(BaseModel):
    status:     str
    model:      str
    data_rows:  int
    products:   int
