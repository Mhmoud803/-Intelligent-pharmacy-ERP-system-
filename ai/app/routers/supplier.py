import os
import sys
import warnings
import time
import traceback
from datetime import datetime
from typing import Dict, List, Literal, Optional

warnings.filterwarnings("ignore")

from fastapi import APIRouter, HTTPException
from fastapi.responses import JSONResponse
from pydantic import BaseModel, Field, field_validator

from app.supplier.db_loader          import load_supplier_data
from app.supplier.feature_engineering import compute_supplier_features, normalize_features
from app.supplier.pca_weighting       import compute_pca_weights
from app.supplier.ztopsis             import rank_suppliers
from app.supplier.optimizer           import build_supplier_product_data_from_quotes, optimize_allocation
from app.supplier import config

router = APIRouter(tags=["Supplier Recommendation"])

# ── Simple in-memory cache (TTL = 5 minutes) ─────────────────────────────────
_cache: dict = {"result": None, "ts": 0.0}
CACHE_TTL = int(os.getenv("ANALYTICS_CACHE_TTL", "300"))  # seconds


def _run_pipeline() -> dict:
    """Execute the full supplier analytics pipeline and return a JSON-serialisable dict."""
    t0 = time.time()

    # 1. Load data
    suppliers, orders, data_source = load_supplier_data()

    # 2. Feature engineering
    features     = compute_supplier_features(orders, suppliers)
    norm_features = normalize_features(features)

    # 3. PCA weighting
    criteria = config.RANKING_CRITERIA
    pca_scores, selected_criteria = compute_pca_weights(norm_features, criteria)

    # 4. Fuzzy-TOPSIS ranking
    ranking = rank_suppliers(norm_features, selected_criteria, pca_scores)

    # 5. Determine trend per supplier (OnTimeTrend > 0.01 = up, < -0.01 = down)
    def _trend(val: float) -> str:
        if val > 0.01:
            return "up"
        if val < -0.01:
            return "down"
        return "stable"

    # 6. Build response payload
    ranked_suppliers = []
    for _, row in ranking.iterrows():
        sid   = row["SupplierID"]
        sname = row["Supplier"]
        feat  = features[features["SupplierID"] == sid]

        if feat.empty:
            feat_row = {}
        else:
            feat_row = feat.iloc[0].to_dict()

        on_time_rate  = float(feat_row.get("OnTimeRate",  0))
        fill_rate     = float(feat_row.get("FillRate",    0))
        quality_rate  = float(feat_row.get("QualityRate", 0))
        avg_price     = float(feat_row.get("AvgPrice",    0))
        ot_trend_raw  = float(feat_row.get("OnTimeTrend", 0))
        q_trend_raw   = float(feat_row.get("QualityTrend",0))

        # Normalised performance scores (0-10)
        nfeat = norm_features[norm_features["SupplierID"] == sid]
        nrow  = nfeat.iloc[0].to_dict() if not nfeat.empty else {}

        # Compute total orders for this supplier
        sup_orders  = orders[orders["SupplierID"] == sid]
        total_orders = len(sup_orders)
        total_value  = float((sup_orders["UnitsOrdered"] * sup_orders["UnitPrice"]).sum())

        # AI-derived composite score → translate to 0-5 star rating
        cc_score = float(row["CC_Score"])
        star_rating = round(1 + cc_score * 4, 1)   # maps [0..1] → [1..5]

        ranked_suppliers.append({
            "rank":          int(row["Rank"]),
            "supplierId":    str(sid),
            "name":          str(sname),
            "ccScore":       round(cc_score, 4),
            "rating":        star_rating,
            "trend":         _trend(ot_trend_raw),
            "totalOrders":   total_orders,
            "totalValue":    round(total_value, 2),
            "kpis": {
                "onTimeRate":    round(on_time_rate * 100, 1),   # → % 0-100
                "fillRate":      round(fill_rate    * 100, 1),
                "qualityRate":   round(quality_rate * 100, 1),
                "avgPrice":      round(avg_price,    2),
                "onTimeTrend":   round(ot_trend_raw * 100, 2),   # pp change
                "qualityTrend":  round(q_trend_raw  * 100, 2),
            },
            "performanceScores": {
                "delivery":      round(float(nrow.get("OnTimeRate",  5)), 2),
                "fill":          round(float(nrow.get("FillRate",    5)), 2),
                "quality":       round(float(nrow.get("QualityRate", 5)), 2),
                "price":         round(float(nrow.get("PriceScore",  5)), 2),
                "deliveryTrend": round(float(nrow.get("OnTimeTrend", 5)), 2),
                "qualityTrend":  round(float(nrow.get("QualityTrend",5)), 2),
            },
            # Radar chart data (0-100 scale)
            "radarData": [
                {"metric": "التسليم في الموعد", "score": round(on_time_rate  * 100, 1)},
                {"metric": "معدل التعبئة",       "score": round(fill_rate     * 100, 1)},
                {"metric": "الجودة",             "score": round(quality_rate  * 100, 1)},
                {"metric": "التنافسية السعرية",  "score": round(float(nrow.get("PriceScore", 5)) * 10, 1)},
                {"metric": "اتجاه التسليم",      "score": round(float(nrow.get("OnTimeTrend",  5)) * 10, 1)},
                {"metric": "اتجاه الجودة",       "score": round(float(nrow.get("QualityTrend", 5)) * 10, 1)},
            ],
        })

    # 7. Summary KPIs (portfolio-level)
    n = len(ranked_suppliers)
    summary = {
        "avgOnTimeRate":   round(sum(s["kpis"]["onTimeRate"]  for s in ranked_suppliers) / max(n, 1), 1),
        "avgQualityRate":  round(sum(s["kpis"]["qualityRate"] for s in ranked_suppliers) / max(n, 1), 1),
        "avgFillRate":     round(sum(s["kpis"]["fillRate"]    for s in ranked_suppliers) / max(n, 1), 1),
        "avgRating":       round(sum(s["rating"]             for s in ranked_suppliers) / max(n, 1), 2),
        "totalSuppliersAnalyzed": n,
        "topSupplierName": ranked_suppliers[0]["name"] if ranked_suppliers else "",
    }

    elapsed = round(time.time() - t0, 3)
    return {
        "status":       "success",
        "dataSource":   data_source,
        "generatedAt":  datetime.now().isoformat(timespec="seconds"),
        "computedInSec": elapsed,
        "suppliers":    ranked_suppliers,
        "summary":      summary,
    }


def get_cached_result() -> dict:
    now = time.time()
    if _cache["result"] is None or (now - _cache["ts"]) > CACHE_TTL:
        _cache["result"] = _run_pipeline()
        _cache["ts"]     = now
    return _cache["result"]


class SupplierQuote(BaseModel):
    supplierId: str = Field(..., min_length=1)
    supplierName: str = Field(..., min_length=1)
    productId: str = Field(..., min_length=1)
    unitPrice: float = Field(..., gt=0)


class RecommendationConstraints(BaseModel):
    minSuppliers: Optional[int] = Field(default=None, ge=1)
    maxSuppliers: Optional[int] = Field(default=None, ge=1)
    maxSuppliersPerProduct: Optional[int] = Field(default=None, ge=1)
    minOrderQty: Optional[float] = Field(default=None, gt=0)


class SupplierRecommendationRequest(BaseModel):
    demands: Dict[str, float] = Field(..., min_length=1)
    quotes: List[SupplierQuote] = Field(..., min_length=1)
    topNSuppliersFromRanking: Optional[int] = Field(default=20, ge=1, le=50)
    objective: Optional[Literal["cost", "balanced"]] = "balanced"
    costWeight: Optional[float] = Field(default=1.0, gt=0)
    performanceWeight: Optional[float] = Field(default=1.0, ge=0)
    constraints: Optional[RecommendationConstraints] = Field(default_factory=RecommendationConstraints)

    @field_validator("topNSuppliersFromRanking", mode="before")
    @classmethod
    def _default_top_n(cls, v):
        return 20 if v is None else v

    @field_validator("objective", mode="before")
    @classmethod
    def _default_objective(cls, v):
        return "balanced" if v is None or v == "" else v

    @field_validator("costWeight", mode="before")
    @classmethod
    def _default_cost_weight(cls, v):
        return 1.0 if v is None else v

    @field_validator("performanceWeight", mode="before")
    @classmethod
    def _default_perf_weight(cls, v):
        return 1.0 if v is None else v

    @field_validator("constraints", mode="before")
    @classmethod
    def _default_constraints(cls, v):
        return {} if v is None else v


@router.get("/api/analytics/suppliers")
def get_supplier_analytics():
    try:
        return get_cached_result()
    except Exception:
        tb = traceback.format_exc()
        print(f"[ERROR] Pipeline failed:\n{tb}")
        return JSONResponse(
            status_code=500,
            content={"status": "error", "message": "Pipeline execution failed", "detail": tb},
        )


@router.post("/api/analytics/suppliers/refresh")
def refresh_analytics():
    """Invalidate the cache so the next GET re-runs the full pipeline."""
    _cache["result"] = None
    _cache["ts"]     = 0.0
    try:
        result = get_cached_result()
        return {"status": "refreshed", **result}
    except Exception:
        tb = traceback.format_exc()
        return JSONResponse(
            status_code=500,
            content={"status": "error", "message": "Refresh failed", "detail": tb},
        )


@router.post("/api/recommendations/suppliers")
def recommend_suppliers(req: SupplierRecommendationRequest):
    """
    End-to-end recommendation:
      - Uses cached TOPSIS ccScore as the performance score per supplier.
      - Uses backend-provided RFQ quotes (supplier-product unit prices) + product demands.
      - Solves an allocation problem (LP/MIP via PuLP).
    """
    try:
        if any(v <= 0 for v in req.demands.values()):
            return JSONResponse(
                status_code=422,
                content={"status": "error", "message": "All demand quantities must be > 0"},
            )

        analytics = get_cached_result()
        if analytics.get("status") != "success":
            return JSONResponse(
                status_code=500,
                content={"status": "error", "message": "Analytics pipeline not ready"},
            )

        import pandas as pd
        ranking_df = pd.DataFrame([
            {"SupplierID": s["supplierId"], "Supplier": s["name"], "CC_Score": s["ccScore"], "Rank": s["rank"]}
            for s in (analytics.get("suppliers") or [])
        ])
        if ranking_df.empty:
            return JSONResponse(
                status_code=500,
                content={"status": "error", "message": "No ranking data available"},
            )
        ranking_df = ranking_df.sort_values("Rank", ascending=True).reset_index(drop=True)

        supplier_product_data = build_supplier_product_data_from_quotes(
            ranking_df=ranking_df,
            quotes=[q.model_dump() for q in req.quotes],
            demands=req.demands,
            top_n=req.topNSuppliersFromRanking,
        )

        if supplier_product_data.empty:
            print(
                f"[WARN] 422 'No usable quote lines' for request: "
                f"demand_products={list(req.demands.keys())[:10]}, "
                f"quote_count={len(req.quotes)}, "
                f"first_quotes={[ (q.supplierId, q.productId, q.unitPrice) for q in req.quotes[:5] ]}, "
                f"ranking_ids={ranking_df['SupplierID'].astype(str).head(10).tolist()}"
            )
            return JSONResponse(
                status_code=422,
                content={
                    "status": "error",
                    "message": "No usable quote lines after filtering by demands and top-N ranking suppliers.",
                    "hint": "Ensure quote.productId exists in demands and quote.supplierId (or supplierName) matches analytics output.",
                },
            )

        alloc_df, total_cost, total_reliability = optimize_allocation(
            supplier_product_data=supplier_product_data,
            demands=req.demands,
            objective=req.objective,
            cost_weight=req.costWeight,
            performance_weight=req.performanceWeight,
            min_suppliers=req.constraints.minSuppliers,
            max_suppliers=req.constraints.maxSuppliers,
            max_suppliers_per_product=req.constraints.maxSuppliersPerProduct,
            min_order_qty=req.constraints.minOrderQty,
        )

        if alloc_df.empty:
            print(
                f"[WARN] 422 'No feasible allocation' for request: "
                f"demand_products={list(req.demands.keys())[:10]}, "
                f"supplier_product_data_rows={len(supplier_product_data)}, "
                f"constraints={req.constraints.model_dump()}"
            )
            return JSONResponse(
                status_code=422,
                content={"status": "error", "message": "No feasible allocation found given constraints and quotes."},
            )

        allocations = alloc_df.to_dict(orient="records")
        used_suppliers = sorted({row["Supplier"] for row in allocations})

        supplier_scores = {
            s["name"]: {"supplierId": s["supplierId"], "ccScore": s["ccScore"], "rating": s["rating"]}
            for s in (analytics.get("suppliers") or [])
        }
        # For suppliers the optimizer selected that aren't in the ranking (e.g. new
        # suppliers given a neutral score), fall back to the PerformanceScore the
        # optimizer actually used so the UI never shows ccScore=0 for a used supplier.
        perf_by_supplier = (
            supplier_product_data.groupby("Supplier")["PerformanceScore"].mean().to_dict()
        )
        recommended_suppliers = []
        for n in used_suppliers:
            entry = {"name": n, **(supplier_scores.get(n) or {})}
            if entry.get("ccScore") is None and n in perf_by_supplier:
                fallback_cc = float(perf_by_supplier[n])
                entry["ccScore"] = round(fallback_cc, 4)
                entry["rating"] = round(1.0 + 4.0 * fallback_cc, 2)  # 1..5 star scale
            recommended_suppliers.append(entry)

        total_qty = sum(float(v) for v in req.demands.values())
        avg_perf = (float(total_reliability) / total_qty) if total_qty > 0 else 0.0

        return {
            "status": "success",
            "aiMode": "ai",
            "dataSource": analytics.get("dataSource"),
            "generatedAt": datetime.now().isoformat(timespec="seconds"),
            "objective": req.objective,
            "constraints": req.constraints.model_dump(),
            "summary": {
                "totalCost": round(float(total_cost), 2),
                "avgPerformanceScore": round(avg_perf, 4),
                "usedSuppliersCount": len(used_suppliers),
            },
            "recommendedSuppliers": recommended_suppliers,
            "allocations": allocations,
        }
    except Exception:
        tb = traceback.format_exc()
        print(f"[ERROR] Recommendation failed:\n{tb}")
        return JSONResponse(
            status_code=500,
            content={"status": "error", "message": "Recommendation failed", "detail": tb},
        )


# ── Supplier Lead Time Prediction ML Endpoints ────────────────────────────────

class LeadTimePredictionRequest(BaseModel):
    supplierId: str = Field(..., min_length=1)
    productId: str = Field(..., min_length=1)
    quantity: int = Field(..., gt=0)
    orderDate: str = Field(..., min_length=10) # e.g. "2026-05-25"


@router.post("/api/analytics/suppliers/predict-lead-time")
def predict_supplier_lead_time(req: LeadTimePredictionRequest):
    try:
        from app.supplier.lead_time_predictor import LeadTimePredictor
        predictor = LeadTimePredictor()
        
        predicted_days, is_cold_start = predictor.predict_lead_time(
            supplier_id=req.supplierId,
            product_id=req.productId,
            quantity=req.quantity,
            order_date_str=req.orderDate
        )
        
        return {
            "status": "success",
            "supplierId": req.supplierId,
            "productId": req.productId,
            "predictedLeadTimeDays": predicted_days,
            "isColdStart": is_cold_start
        }
    except Exception as e:
        tb = traceback.format_exc()
        print(f"[ERROR] Lead time prediction failed:\n{tb}")
        return JSONResponse(
            status_code=500,
            content={"status": "error", "message": str(e), "detail": tb}
        )


@router.post("/api/analytics/suppliers/train-lead-time")
def train_supplier_lead_time_model():
    try:
        from app.supplier.lead_time_predictor import LeadTimePredictor
        predictor = LeadTimePredictor()
        result = predictor.train_model()
        return result
    except Exception as e:
        tb = traceback.format_exc()
        print(f"[ERROR] Lead time model training failed:\n{tb}")
        return JSONResponse(
            status_code=500,
            content={"status": "error", "message": str(e), "detail": tb}
        )

