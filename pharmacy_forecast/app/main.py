"""
main.py
───────
FastAPI application — pharmacy demand forecasting via Chronos-2.

Endpoints
─────────
GET  /health                    → liveness probe
GET  /api/v1/products           → list all products
GET  /api/v1/products/{code}    → single product metadata
POST /api/v1/forecast           → run demand forecast + order recommendation
GET  /docs                      → Swagger UI  (for web team)
GET  /redoc                     → ReDoc       (alternative docs)
GET  /openapi.json              → raw OpenAPI schema
"""

import logging
import os
import asyncio
from contextlib import asynccontextmanager

import numpy as np
from fastapi import FastAPI, HTTPException, status
from fastapi.middleware.cors import CORSMiddleware
from dotenv import load_dotenv

from app.forecaster import forecast_product, get_pipeline
from app.preprocess import (
    clear_preprocessed_cache,
    get_all_products,
    get_preprocessed,
    get_product_info,
    get_product_series,
)
from app.schemas import (
    ForecastRequest,
    ForecastResponse,
    HealthResponse,
    ProductDetailResponse,
    ProductItem,
    ProductListResponse,
    WeekForecast,
)

load_dotenv()

# ── Logging ────────────────────────────────────────────────────────────────────
logging.basicConfig(
    level=logging.INFO,
    format="%(asctime)s  %(levelname)-8s  %(name)s — %(message)s",
)
logger = logging.getLogger(__name__)


# ── Startup: pre-load data + model ────────────────────────────────────────────
@asynccontextmanager
async def lifespan(app: FastAPI):
    logger.info("── Startup: preprocessing sales data …")
    get_preprocessed()

    logger.info("── Startup: loading Chronos-2 model …")
    try:
        get_pipeline()
    except Exception as exc:
        logger.warning("Chronos-2 preload failed; API will stay up and retry on forecast requests: %s", exc)

    logger.info("── Startup complete. API is ready.")
    yield
    logger.info("── Shutdown.")


# ── App ────────────────────────────────────────────────────────────────────────
app = FastAPI(
    title="Pharmacy Demand Forecasting API",
    description=(
        "Chronos-2 powered demand forecasting for pharmacy ERP inventory management.\n\n"
        "**How it works**\n"
        "1. Call `POST /api/v1/forecast` with a product code + stock levels.\n"
        "2. Chronos-2 reads the product's full weekly sales history.\n"
        "3. Returns per-week point forecasts, 80 % and 95 % confidence intervals, "
        "and a recommended order quantity.\n\n"
        "**Reorder formula**\n"
        "`recommended_order = max(0, Σ forecast + safety_stock − current_stock)`\n\n"
        "`safety_stock = safety_stock_weeks × trailing_8w_avg_demand`"
    ),
    version="1.0.0",
    lifespan=lifespan,
    contact={"name": "ML Engineering Team"},
    license_info={"name": "Internal Use Only"},
)

# ── CORS — allow web team's domain ────────────────────────────────────────────
ALLOWED_ORIGINS = os.getenv("ALLOWED_ORIGINS", "http://localhost:5173,http://localhost:3000").split(",")
app.add_middleware(
    CORSMiddleware,
    allow_origins=ALLOWED_ORIGINS,
    allow_methods=["GET", "POST"],
    allow_headers=["*"],
)


# ── Endpoints ──────────────────────────────────────────────────────────────────

@app.get(
    "/health",
    response_model=HealthResponse,
    tags=["System"],
    summary="Liveness probe",
    description="Returns 200 when the model and data are loaded and ready.",
)
async def health():
    full = await asyncio.to_thread(get_preprocessed)
    model_source = os.getenv("CHRONOS_MODEL_SOURCE", "amazon/chronos-2")
    return HealthResponse(
        status="ok",
        model=model_source,
        data_rows=len(full),
        products=full["product_code"].nunique(),
    )


@app.get(
    "/api/v1/products",
    response_model=ProductListResponse,
    tags=["Products"],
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


@app.get(
    "/api/v1/products/{product_code}",
    response_model=ProductDetailResponse,
    tags=["Products"],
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


@app.post(
    "/api/v1/forecast",
    response_model=ForecastResponse,
    tags=["Forecast"],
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


@app.post(
    "/api/v1/cache/refresh",
    tags=["System"],
    summary="Refresh preprocessed sales cache",
    description="Clears cached preprocessed sales data so the next request reloads from source data.",
)
async def refresh_cache():
    await asyncio.to_thread(clear_preprocessed_cache)
    return {"status": "ok", "message": "Preprocessed cache cleared."}
