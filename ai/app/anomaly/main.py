"""
main.py — Anomaly Detection API
================================
Endpoints (same pattern as Demand Forecasting API):
  GET  /health
  GET  /api/v1/products
  GET  /api/v1/products/{product_code}
  GET  /api/v1/summary
  POST /api/v1/analytics
  POST /api/v1/backorder
  GET  /docs
"""

import logging
import os
import traceback
from contextlib import asynccontextmanager

from fastapi import FastAPI, HTTPException, status
from fastapi.middleware.cors import CORSMiddleware

from app.analytics_engine import get_engine, init_engine
from app.preprocess import (
    get_all_products,
    get_preprocessed,
    get_product_info,
)
from app.schemas import (
    AnalyticsRequest,
    BackorderRequest,
    BackorderResult,
    HealthResponse,
    ProductAnalyticsResponse,
    ProductDetailResponse,
    ProductItem,
    ProductListResponse,
    SeasonalityResult,
    SummaryResponse,
    TurnoverResult,
)

logging.basicConfig(
    level=logging.INFO,
    format="%(asctime)s  %(levelname)-8s  %(name)s — %(message)s",
)
logger = logging.getLogger(__name__)


# ── Lifespan (mirrors demand forecasting exactly) ──────────────────────────────
@asynccontextmanager
async def lifespan(app: FastAPI):
    logger.info("── Startup: preprocessing pharmacy data …")
    full = get_preprocessed()

    logger.info("── Startup: training backorder model + running all analytics …")
    init_engine(full)

    logger.info("── Startup complete. Anomaly Detection API is ready.")
    yield
    logger.info("── Shutdown.")


# ── App ────────────────────────────────────────────────────────────────────────
app = FastAPI(
    title="Pharmacy Anomaly Detection API",
    description=(
        "ML-powered inventory anomaly detection for pharmacy ERP.\n\n"
        "**Three analytics components:**\n"
        "- **Turnover Classification** — Fast / Medium / Slow / Non-Moving\n"
        "- **Seasonality Detection** — CV-based with noise guard for low-volume items\n"
        "- **Backorder Risk** — XGBoost trained on Kaggle → inferred on pharmacy data\n\n"
        "**Preprocessing (shared with Demand Forecasting pipeline):**\n"
        "- Cold Start: each product starts from its own first sale week\n"
        "- Clip negatives · Winsorization (99th pct) · Strip → Box (÷3)\n\n"
        "**Reference:** Khajjou, *Anomaly Detection in Inventory Management "
        "Using Machine Learning*, Al Akhawayn University, 2023."
    ),
    version="1.0.0",
    lifespan=lifespan,
)

app.add_middleware(
    CORSMiddleware,
    allow_origins=os.getenv("ALLOWED_ORIGINS", "*").split(","),
    allow_methods=["GET", "POST"],
    allow_headers=["*"],
)


# ── Endpoints ──────────────────────────────────────────────────────────────────

@app.get("/health", response_model=HealthResponse, tags=["System"])
async def health():
    full   = get_preprocessed()
    engine = get_engine()
    return HealthResponse(
        status="ok",
        model="xgboost-backorder · cv-seasonality · volume-turnover",
        products=full["product_code"].nunique(),
        kaggle_model_trained=(
            engine._bp is not None and engine._bp._is_trained
        ),
    )


@app.get("/api/v1/products", response_model=ProductListResponse, tags=["Products"])
async def list_products():
    full     = get_preprocessed()
    products = get_all_products(full)
    return ProductListResponse(
        total=len(products),
        products=[ProductItem(**p) for p in products],
    )


@app.get(
    "/api/v1/products/{product_code}",
    response_model=ProductDetailResponse,
    tags=["Products"],
    responses={404: {"description": "Product not found"}},
)
async def product_detail(product_code: str):
    full   = get_preprocessed()
    engine = get_engine()

    try:
        info = get_product_info(product_code, full)
    except ValueError as e:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail=str(e))

    try:
        result = engine.get_product_result(product_code)
    except ValueError as e:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail=str(e))

    return ProductDetailResponse(
        **info,
        movement_category    = result["turnover"]["movement_category"],
        seasonality_label    = result["seasonality"]["seasonality_label"],
        backorder_risk_flag  = result["backorder"]["backorder_risk_flag"],
        backorder_risk_proba = result["backorder"]["backorder_risk_proba"],
    )


@app.get("/api/v1/summary", response_model=SummaryResponse, tags=["Analytics"])
async def summary():
    """Aggregate analytics KPIs across all pharmacy products."""
    try:
        return SummaryResponse(**get_engine().get_summary())
    except RuntimeError as e:
        raise HTTPException(status_code=503, detail=str(e))


@app.post(
    "/api/v1/analytics",
    response_model=ProductAnalyticsResponse,
    tags=["Analytics"],
    responses={
        404: {"description": "Product not found"},
        503: {"description": "Engine not ready"},
    },
)
async def full_analytics(req: AnalyticsRequest):
    """
    Return the complete Turnover + Seasonality + Backorder result
    for a single product.
    """
    try:
        result = get_engine().get_product_result(req.product_code)
    except ValueError as e:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail=str(e))
    except RuntimeError as e:
        raise HTTPException(status_code=503, detail=str(e))
    except Exception:
        logger.error("Analytics failed:\n%s", traceback.format_exc())
        raise HTTPException(status_code=500, detail="Internal analytics error.")

    return ProductAnalyticsResponse(
        product_code = result["product_code"],
        item_name    = result["item_name"],
        turnover     = TurnoverResult(**result["turnover"]),
        seasonality  = SeasonalityResult(**result["seasonality"]),
        backorder    = BackorderResult(**result["backorder"]),
    )


@app.post(
    "/api/v1/backorder",
    response_model=BackorderResult,
    tags=["Analytics"],
    responses={404: {"description": "Product not found"}},
)
async def backorder_risk(req: BackorderRequest):
    """Return only the backorder risk score for a single product."""
    try:
        result = get_engine().get_product_result(req.product_code)
    except ValueError as e:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail=str(e))

    return BackorderResult(**result["backorder"])
