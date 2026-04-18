# Pharmacy Supplier Recommendation Service (AI)

This folder contains the **Purchases AI** microservice used by the pharmacy ERP to:

- **Analyze** suppliers (KPIs + TOPSIS `ccScore`)
- **Recommend** suppliers for purchase demands using:
  - TOPSIS `ccScore` (performance) + backend-provided RFQ quotes (unit prices)
  - A constrained allocation optimizer (PuLP)

## Run locally

```bash
cd Ai/pharmacy-supplier-recommendation-system
python3 -m pip install -r requirements.txt
python3 api.py
```

Defaults to port **5001** (override with `PORT=5002` etc).

## Swagger UI

- `http://localhost:5001/docs`

## Data source (database vs fallback)

The service attempts to read from PostgreSQL first:

- Supplier master: table `supplier` (active suppliers)
- Order/performance log: table `public.ai_supplier_order_log`

If the DB is unavailable, or there is insufficient data, it automatically falls back to synthetic data.

You can check what was used via:

- `GET /api/analytics/suppliers` → `dataSource` field (`database`, `synthetic_with_real_names`, `synthetic`)

## Environment variables (recommended)

Create a `.env` (or export env vars) for DB connectivity:

- `DB_HOST` (default `localhost`)
- `DB_PORT` (default `5432`)
- `DB_NAME` (default `pharmacy`)
- `DB_USER` (default `postgres`)
- `DB_PASSWORD` (default is currently set in code; override in env for your machine)

Cache / server:

- `PORT` (default `5001`)
- `ANALYTICS_CACHE_TTL` (seconds, default `300`)

## API summary

### Analytics (existing)

- `GET /health`
- `GET /api/analytics/suppliers`
- `POST /api/analytics/suppliers/refresh`

### Recommendations (for Purchases integration)

- `POST /api/recommendations/suppliers`

The backend provides:

- `demands`: `{ productId: quantity }`
- `quotes`: list of `{ supplierId, supplierName, productId, unitPrice }`

The service returns:

- recommended supplier set
- allocation per product
- summary (total cost + average performance score)

**Important for integration**:

- Prefer matching by **`supplierId`** (stable).
- `supplierName` is treated as display only (fallback matching).

