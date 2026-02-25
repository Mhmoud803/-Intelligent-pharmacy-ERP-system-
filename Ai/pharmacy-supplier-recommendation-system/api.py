"""
api.py  –  Pharmacy Supplier Analytics REST API
================================================
Exposes the PCA + Fuzzy-TOPSIS supplier ranking model over HTTP so that
the Spring Boot backend can consume results via WebClient.

Usage:
    cd Ai/pharmacy-supplier-recommendation-system
    python api.py

Endpoints:
    GET  /health                        → service health check
    GET  /api/analytics/suppliers       → full ranking + KPIs (JSON)
    POST /api/analytics/suppliers/refresh  → invalidate cached result, re-run

Port: 5001  (configurable via PORT env var)
"""

import os
import sys
import warnings
import time
import traceback
from datetime import datetime

warnings.filterwarnings("ignore")

# ── Add src/ to the path (allows `from src.xxx import ...`) ──────────────────
SCRIPT_DIR = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, SCRIPT_DIR)

from flask import Flask, jsonify, request
from flask_cors import CORS

from src.db_loader          import load_supplier_data
from src.feature_engineering import compute_supplier_features, normalize_features
from src.pca_weighting       import compute_pca_weights
from src.ztopsis             import rank_suppliers
from src import config

app = Flask(__name__)
CORS(app)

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


def _get_cached_result() -> dict:
    now = time.time()
    if _cache["result"] is None or (now - _cache["ts"]) > CACHE_TTL:
        _cache["result"] = _run_pipeline()
        _cache["ts"]     = now
    return _cache["result"]


# ── Routes ────────────────────────────────────────────────────────────────────

@app.route("/health", methods=["GET"])
def health():
    return jsonify({"status": "ok", "service": "supplier-analytics", "timestamp": datetime.now().isoformat()}), 200


@app.route("/api/analytics/suppliers", methods=["GET"])
def get_supplier_analytics():
    try:
        result = _get_cached_result()
        return jsonify(result), 200
    except Exception:
        tb = traceback.format_exc()
        print(f"[ERROR] Pipeline failed:\n{tb}")
        return jsonify({"status": "error", "message": "Pipeline execution failed", "detail": tb}), 500


@app.route("/api/analytics/suppliers/refresh", methods=["POST"])
def refresh_analytics():
    """Invalidate the cache so the next GET re-runs the full pipeline."""
    _cache["result"] = None
    _cache["ts"]     = 0.0
    try:
        result = _get_cached_result()
        return jsonify({"status": "refreshed", **result}), 200
    except Exception:
        tb = traceback.format_exc()
        return jsonify({"status": "error", "message": "Refresh failed", "detail": tb}), 500


# ── Entry point ───────────────────────────────────────────────────────────────

if __name__ == "__main__":
    port = int(os.getenv("PORT", "5001"))
    print(f"\n{'='*60}")
    print("  Pharmacy Supplier Analytics API")
    print(f"  http://localhost:{port}/api/analytics/suppliers")
    print(f"{'='*60}\n")
    # Pre-warm the cache on startup
    try:
        print("Pre-warming analytics cache...")
        _get_cached_result()
        print("Cache ready.\n")
    except Exception as exc:
        print(f"Pre-warm failed (will retry on first request): {exc}\n")
    app.run(host="0.0.0.0", port=port, debug=False)
