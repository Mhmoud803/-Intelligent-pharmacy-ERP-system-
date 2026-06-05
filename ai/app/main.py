"""
main.py
───────
Consolidated FastAPI application — Pharmacy Supplier recommendation & Demand Forecasting.

Endpoints
─────────
GET  /health                                → combined liveness/readiness probe
GET  /api/analytics/suppliers               → full supplier ranking + KPIs (JSON)
POST /api/analytics/suppliers/refresh       → invalidate cached result, re-run supplier pipeline
POST /api/recommendations/suppliers         → end-to-end supplier allocation optimization
GET  /api/v1/products                       → list all demand forecast products
GET  /api/v1/products/{code}                → single demand forecast product metadata
POST /api/v1/forecast                       → run Chronos-2 demand forecast & order recommendation
POST /api/v1/cache/refresh                  → refresh preprocessed sales cache
GET  /docs                                  → Swagger UI
"""

import logging
import os
import asyncio
from datetime import datetime
from contextlib import asynccontextmanager

from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware
from fastapi.responses import RedirectResponse
from dotenv import load_dotenv

from app.routers import supplier, forecast, anomaly
from app.forecast.preprocess import get_preprocessed
from app.forecast.forecaster import get_pipeline
from app.routers.supplier import get_cached_result
from app.anomaly.preprocess import get_preprocessed as get_anomaly_preprocessed
from app.anomaly.analytics_engine import init_engine as init_anomaly_engine

load_dotenv()

# ── Logging ────────────────────────────────────────────────────────────────────
logging.basicConfig(
    level=logging.INFO,
    format="%(asctime)s  %(levelname)-8s  %(name)s — %(message)s",
)
logger = logging.getLogger(__name__)


# ── Startup: pre-load data + models ───────────────────────────────────────────
@asynccontextmanager
async def lifespan(app: FastAPI):
    logger.info("── Startup: pre-warming Supplier Analytics cache …")
    try:
        # Pre-warm the supplier cache on startup
        await asyncio.to_thread(get_cached_result)
        logger.info("Supplier Analytics cache pre-warmed successfully.")
    except Exception as exc:
        logger.warning("Supplier Analytics pre-warm failed; will retry on first request: %s", exc)

    logger.info("── Startup: preprocessing Sales Forecasting data …")
    try:
        await asyncio.to_thread(get_preprocessed)
    except Exception as exc:
        logger.warning("Sales preprocessing preload failed: %s", exc)

    logger.info("── Startup: loading Chronos-2 model …")
    try:
        await asyncio.to_thread(get_pipeline)
    except Exception as exc:
        logger.warning("Chronos-2 preload failed; API will stay up and retry on forecast requests: %s", exc)

    logger.info("── Startup: pre-warming Inventory Anomaly & Backorder Analytics engine …")
    try:
        full_anomaly = await asyncio.to_thread(get_anomaly_preprocessed)
        await asyncio.to_thread(init_anomaly_engine, full_anomaly)
        logger.info("Inventory Anomaly Analytics engine initialized successfully.")
    except Exception as exc:
        logger.warning("Inventory Anomaly Analytics startup failed: %s", exc)

    logger.info("── Startup complete. Unified AI service is ready.")
    yield
    logger.info("── Shutdown.")


# ── App Initialization ────────────────────────────────────────────────────────
app = FastAPI(
    title="Intelligent Pharmacy AI Service",
    description=(
        "Unified service containing: \n"
        "1. **Pharmacy Supplier Recommendation & Analytics**: Multi-criteria supplier ranking using Fuzzy-TOPSIS and LP-based order allocation optimization.\n"
        "2. **Demand Forecasting**: Chronos-2 deep learning model wrapper for pharmacy ERP inventory replenishment."
    ),
    version="1.0.0",
    lifespan=lifespan,
    contact={"name": "ML & Backend Engineering Team"},
)

# ── CORS ──────────────────────────────────────────────────────────────────────
ALLOWED_ORIGINS = os.getenv("ALLOWED_ORIGINS", "http://localhost:5173,http://localhost:3000").split(",")
app.add_middleware(
    CORSMiddleware,
    allow_origins=ALLOWED_ORIGINS,
    allow_credentials=False,
    allow_methods=["*"],
    allow_headers=["*"],
)

# ── Include Routers ───────────────────────────────────────────────────────────
app.include_router(supplier.router)
app.include_router(forecast.router)
app.include_router(anomaly.router)


# ── Routes ────────────────────────────────────────────────────────────────────

@app.get("/", include_in_schema=False)
def root():
    return RedirectResponse(url="/docs")


@app.get(
    "/health",
    tags=["System"],
    summary="Combined health probe",
    description="Returns 200 when the service is healthy, containing metrics of preloaded forecast data and Chronos-2 config.",
)
async def health():
    try:
        full = await asyncio.to_thread(get_preprocessed)
        data_rows = len(full)
        products = full["product_code"].nunique()
    except Exception:
        data_rows = 0
        products = 0

    model_source = os.getenv("CHRONOS_MODEL_SOURCE", "amazon/chronos-2")

    return {
        "status": "ok",
        "service": "intelligent-pharmacy-ai-service",
        "model": model_source,
        "data_rows": data_rows,
        "products": products,
        "timestamp": datetime.now().isoformat(),
    }


# ── Entry point ───────────────────────────────────────────────────────────────

if __name__ == "__main__":
    import uvicorn

    host = os.getenv("HOST", "0.0.0.0")
    port = int(os.getenv("PORT", "8000"))
    
    print(f"\n{'='*60}")
    print("  Intelligent Pharmacy AI Service (Consolidated FastAPI)")
    print(f"  Swagger Docs: http://{host}:{port}/docs")
    print(f"{'='*60}\n")
    
    uvicorn.run(app, host=host, port=port, reload=False)
