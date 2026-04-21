# Pharmacy Demand Forecasting API

Chronos-2 powered demand forecasting service for pharmacy ERP inventory management.

---

## Table of Contents
1. [Project Structure](#project-structure)
2. [Quick Start (Local)](#quick-start-local)
3. [Quick Start (Docker)](#quick-start-docker)
4. [API Reference](#api-reference)
5. [Request / Response Examples](#request--response-examples)
6. [Reorder Formula](#reorder-formula)
7. [Web Team Integration Guide](#web-team-integration-guide)
8. [Configuration](#configuration)
9. [Data Pipeline](#data-pipeline)

---

## Project Structure

```
pharmacy_forecast/
├── app/
│   ├── __init__.py
│   ├── main.py          # FastAPI application & all endpoints
│   ├── preprocess.py    # Data loading, cleaning, weekly aggregation
│   ├── forecaster.py    # Chronos-2 model wrapper
│   └── schemas.py       # Pydantic request/response models
├── data/
│   └── sales.xlsx       # Raw pharmacy sales data (Jan–Jun 2025)
├── Dockerfile
├── docker-compose.yml
├── requirements.txt
├── .env.example
├── pharmacy_forecast.postman_collection.json
└── README.md
```

---

## Quick Start (Local)

### Prerequisites
- Python 3.11+
- pip

### Steps

```bash
# 1. Clone / unzip project
cd pharmacy_forecast

# 2. Create virtual environment
python -m venv .venv
source .venv/bin/activate        # Windows: .venv\Scripts\activate

# 3. Install dependencies
pip install -r requirements.txt

# 4. Run the server
uvicorn app.main:app --host 0.0.0.0 --port 8000 --reload
```

On first startup the server will:
1. Preprocess `data/sales.xlsx` into weekly time-series (~2 s)
2. Download and load `amazon/chronos-2` from HuggingFace (~1-2 min first time, cached after)

> ✅ The server is ready when you see:  
> `── Startup complete. API is ready.`

Open **http://localhost:8000/docs** for the interactive Swagger UI.

---

## Quick Start (Docker)

```bash
# Build image
docker compose build

# Start container
docker compose up -d

# Check logs
docker compose logs -f

# Stop
docker compose down
```

The container starts on port **8000**.  
Swagger UI: **http://localhost:8000/docs**

---

## API Reference

### Base URL
```
http://<server>:8000
```

### Endpoints

| Method | Path | Description |
|--------|------|-------------|
| `GET`  | `/health` | Liveness probe — confirms model is loaded |
| `GET`  | `/api/v1/products` | List all product codes and names |
| `GET`  | `/api/v1/products/{product_code}` | Historical stats for one product |
| `POST` | `/api/v1/forecast` | **Main endpoint** — run forecast + order recommendation |
| `POST` | `/api/v1/cache/refresh` | Clear preprocessed sales cache (forces reload on next request) |
| `GET`  | `/docs` | Swagger UI (interactive) |
| `GET`  | `/redoc` | ReDoc documentation |
| `GET`  | `/openapi.json` | Raw OpenAPI 3.1 schema |

---

## Request / Response Examples

### POST `/api/v1/forecast`

**Request body**
```json
{
  "product_code":       "S3",
  "weeks_ahead":        4,
  "current_stock":      10.0,
  "safety_stock_weeks": 1.0
}
```

| Field | Type | Required | Default | Description |
|-------|------|----------|---------|-------------|
| `product_code` | string | ✅ | — | ERP product code |
| `weeks_ahead` | int | ❌ | `4` | Forecast horizon (1–26 weeks) |
| `current_stock` | float | ❌ | `0.0` | Units currently on hand |
| `safety_stock_weeks` | float | ❌ | `1.0` | Safety buffer in weeks of avg demand (0–8) |

**Response `200 OK`**
```json
{
  "product_code": "S3",
  "item_name":    "سرنجة 3سم ماسكو",

  "weeks_forecast": [
    { "week": 1, "forecast": 32.5, "lower_80": 24.0, "upper_80": 41.0, "lower_95": 18.0, "upper_95": 48.0 },
    { "week": 2, "forecast": 28.0, "lower_80": 20.0, "upper_80": 36.0, "lower_95": 15.0, "upper_95": 43.0 },
    { "week": 3, "forecast": 30.0, "lower_80": 22.0, "upper_80": 38.0, "lower_95": 16.0, "upper_95": 45.0 },
    { "week": 4, "forecast": 27.0, "lower_80": 19.0, "upper_80": 35.0, "lower_95": 13.0, "upper_95": 41.0 }
  ],

  "total_forecast":    117.5,
  "safety_stock":       33.31,
  "current_stock":      10.0,
  "recommended_order": 140.81,

  "history_weeks":     26,
  "avg_weekly_demand": 33.31
}
```

| Response field | Description |
|----------------|-------------|
| `weeks_forecast[].forecast` | Point estimate (Chronos-2 median) for that week |
| `weeks_forecast[].lower_80 / upper_80` | 80 % confidence interval (10th–90th percentile) |
| `weeks_forecast[].lower_95 / upper_95` | 95 % confidence interval (2.5th–97.5th percentile) |
| `total_forecast` | Sum of all weekly point estimates |
| `safety_stock` | `safety_stock_weeks × trailing_8w_avg_demand` |
| `recommended_order` | Units to order — see formula below |

**Error responses**

| Code | When |
|------|------|
| `404` | `product_code` not found in dataset |
| `422` | Product has fewer than 4 weeks of history |

---

## Reorder Formula

```
safety_stock      = safety_stock_weeks × mean(last 8 weeks of sales)
recommended_order = max(0,  total_forecast  +  safety_stock  −  current_stock)
```

**Example:**
- Forecast next 4 weeks: 117.5 units  
- Safety stock (1 week buffer × 33.31 avg): 33.31 units  
- Current stock: 10 units  
- **Recommended order = max(0, 117.5 + 33.31 − 10) = 140.81 units**

---

## Web Team Integration Guide

### Typical ERP workflow

```
User selects product in ERP
        ↓
POST /api/v1/forecast
  { product_code, current_stock, weeks_ahead, safety_stock_weeks }
        ↓
Display recommended_order as the suggested purchase order quantity
Display weeks_forecast chart with confidence bands (lower_80 / upper_80)
```

### Import the Postman Collection
1. Open Postman → **Import**
2. Select `pharmacy_forecast.postman_collection.json`
3. Set the `base_url` variable to your server address
4. Run requests directly from Postman

### CORS
The API defaults to local frontend origins only (`http://localhost:5173,http://localhost:3000`).  
For production, set `ALLOWED_ORIGINS=https://your-erp-domain.com` in `.env`.

### Content-Type
All endpoints consume and produce `application/json`.

### Authentication
No authentication is implemented — deploy behind your ERP's existing API gateway / firewall.

---

## Configuration

Copy `.env.example` to `.env` and edit:

```env
HOST=0.0.0.0
PORT=8000
ALLOWED_ORIGINS=http://localhost:5173,http://localhost:3000
LOG_LEVEL=INFO
CHRONOS_MODEL_REVISION=6f7f9a7f40f36cc7b0ddfce0a6f5166d536c4ed7
PREPROCESS_CACHE_TTL_SECONDS=900
```

---

## Data Pipeline

```
sales.xlsx
    │
    ▼  preprocess.py
load_raw()          → parse Excel into DataFrame
clean()             → drop bad rows, fix types, remove returns
aggregate_weekly()  → sum qty per product per ISO week
build_full_weekly() → fill missing weeks with 0 (required by Chronos-2)
    │
    ▼  forecaster.py
forecast_product()  → run Chronos-2 on product history
                    → compute safety stock
                    → return recommended_order
```

**Dataset facts (sales.xlsx)**
- 9,773 transactions · Jan 2025 – Jun 2025
- 1,580 unique products
- All quantities aggregated to weekly granularity before forecasting

---

## Notes for Production

- **Model caching**: Chronos-2 is downloaded from HuggingFace on first run and cached in `~/.cache/huggingface/`. In Docker, mount a volume there to avoid re-downloading on each restart.
- **Model pinning**: Model downloads are pinned by commit via `CHRONOS_MODEL_REVISION` for deterministic builds.
- **GPU**: Remove the `torch==2.5.1+cpu` lines from `requirements.txt` and install the CUDA-enabled torch wheel to enable GPU acceleration.
- **Updating data**: Replace `data/sales.xlsx`, then either wait for TTL expiry (`PREPROCESS_CACHE_TTL_SECONDS`) or call `POST /api/v1/cache/refresh`.
- **Workers**: Keep `--workers 1` in the Dockerfile CMD. Multiple workers each load a separate Chronos-2 model copy which exhausts RAM quickly.
