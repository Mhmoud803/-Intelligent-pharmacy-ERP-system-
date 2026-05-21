import logging
import os
import asyncio
import numpy as np
from fastapi import APIRouter, HTTPException, status
from pydantic import BaseModel

from app.forecast.forecaster import forecast_product
from app.forecast.preprocess import (
    clear_preprocessed_cache,
    get_all_products,
    get_preprocessed,
    get_product_info,
    get_product_series,
)
from app.forecast.schemas import (
    ForecastRequest,
    ForecastResponse,
    ProductDetailResponse,
    ProductItem,
    ProductListResponse,
    WeekForecast,
)

logger = logging.getLogger(__name__)

router = APIRouter(tags=["Demand Forecasting"])


@router.get(
    "/api/v1/products",
    response_model=ProductListResponse,
    summary="List all products",
    description=(
        "Returns every product code and name present in the sales dataset. "
        "Use the `product_code` value in forecast requests."
    ),
)
async def list_products():
    full     = await asyncio.to_thread(get_preprocessed)
    products = get_all_products(full)
    return ProductListResponse(
        total=len(products),
        products=[ProductItem(**p) for p in products],
    )


@router.get(
    "/api/v1/products/{product_code}",
    response_model=ProductDetailResponse,
    summary="Get product metadata",
    description="Returns historical sales statistics for a single product.",
    responses={404: {"description": "Product not found"}},
)
async def product_detail(product_code: str):
    full = await asyncio.to_thread(get_preprocessed)
    try:
        info = get_product_info(product_code, full)
    except ValueError as exc:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail=str(exc))
    return ProductDetailResponse(**info)


@router.post(
    "/api/v1/forecast",
    response_model=ForecastResponse,
    summary="Forecast demand & recommended order quantity",
    description=(
        "Core endpoint. Sends the product's full sales history through Chronos-2 "
        "and returns:\n"
        "- Per-week point forecast (median)\n"
        "- 80 % and 95 % confidence intervals\n"
        "- Recommended order quantity (with safety stock)\n\n"
        "**Minimum data requirement**: at least 4 weeks of sales history."
    ),
    responses={
        404: {"description": "Product not found"},
        422: {"description": "Insufficient history (< 4 weeks)"},
    },
)
async def forecast(req: ForecastRequest):
    full = await asyncio.to_thread(get_preprocessed)

    # ── Fetch history ──────────────────────────────────────────────────────────
    try:
        series = get_product_series(req.product_code, full)
        info   = get_product_info(req.product_code, full)
    except ValueError as exc:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail=str(exc))

    history = series.values.astype(np.float32)
    if not np.isfinite(history).all():
        raise HTTPException(
            status_code=status.HTTP_422_UNPROCESSABLE_ENTITY,
            detail=f"Product '{req.product_code}' contains invalid numeric history (NaN/Inf).",
        )

    if len(history) < 4:
        raise HTTPException(
            status_code=status.HTTP_422_UNPROCESSABLE_ENTITY,
            detail=(
                f"Product '{req.product_code}' has only {len(history)} week(s) of data. "
                "Chronos-2 requires at least 4 weeks."
            ),
        )

    # ── Run Chronos-2 ─────────────────────────────────────────────────────────
    result = await asyncio.to_thread(
        forecast_product,
        history=history,
        prediction_length=req.weeks_ahead,
        safety_stock_weeks=req.safety_stock_weeks,
        current_stock=req.current_stock,
    )

    # ── Build response ────────────────────────────────────────────────────────
    weeks_forecast = [
        WeekForecast(
            week=w,
            forecast=f,
            lower_80=l80,
            upper_80=u80,
            lower_95=l95,
            upper_95=u95,
        )
        for w, f, l80, u80, l95, u95 in zip(
            result["weeks"],
            result["forecast"],
            result["lower_80"],
            result["upper_80"],
            result["lower_95"],
            result["upper_95"],
        )
    ]

    return ForecastResponse(
        product_code=req.product_code,
        item_name=info["item_name"],
        weeks_forecast=weeks_forecast,
        total_forecast=result["total_forecast"],
        safety_stock=result["safety_stock"],
        current_stock=result["current_stock"],
        recommended_order=result["recommended_order"],
        history_weeks=info["total_weeks"],
        avg_weekly_demand=info["avg_weekly_qty"],
    )


@router.post(
    "/api/v1/cache/refresh",
    summary="Refresh preprocessed sales cache",
    description="Clears cached preprocessed sales data so the next request reloads from source data.",
)
async def refresh_cache():
    await asyncio.to_thread(clear_preprocessed_cache)
    return {"status": "ok", "message": "Preprocessed cache cleared."}
