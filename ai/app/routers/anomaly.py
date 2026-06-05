import logging
import asyncio
from fastapi import APIRouter, HTTPException, status
from typing import List
from pydantic import BaseModel

from app.anomaly.analytics_engine import get_engine
from app.anomaly.preprocess import get_preprocessed, get_product_info
from app.anomaly.schemas import (
    SummaryResponse,
    ProductDetailResponse,
)

logger = logging.getLogger(__name__)

router = APIRouter(tags=["Inventory Anomaly & Backorder Risk"])

# Mapping between database UUIDs (English) and sales.xlsx product codes (Arabic equivalents)
UUID_TO_CODE = {
    "80055caa-2c8e-4449-aa59-f6433cf82e27": "27249", # Amoxicillin 500mg -> Megamox
    "49709d77-eb34-4360-9276-44caff6d0299": "68307", # Azithromycin 250mg -> Zithrokan
    "88445782-cac8-417b-8496-ff0c8bc4e644": "66979", # Ciprofloxacin 500mg -> Cipro
    "9e4713a8-eabd-4978-b65b-dcdd6efd08a5": "1163",  # Paracetamol 500mg -> Cetal
    "a319c827-118c-45ce-aec3-905cc0bf63ce": "30985", # Ibuprofen 400mg -> Brufen 400mg
}

CODE_TO_UUID = {v: k for k, v in UUID_TO_CODE.items()}

UUID_TO_NAME = {
    "80055caa-2c8e-4449-aa59-f6433cf82e27": "Amoxicillin 500mg",
    "49709d77-eb34-4360-9276-44caff6d0299": "Azithromycin 250mg",
    "88445782-cac8-417b-8496-ff0c8bc4e644": "Ciprofloxacin 500mg",
    "9e4713a8-eabd-4978-b65b-dcdd6efd08a5": "Paracetamol 500mg",
    "a319c827-118c-45ce-aec3-905cc0bf63ce": "Ibuprofen 400mg",
}


class AnomalyProductItem(BaseModel):
    product_code: str
    item_name: str
    movement_category: str
    seasonality_label: str
    backorder_risk_flag: int
    backorder_risk_proba: float
    stock_cover_weeks: float


class AnomalyProductListResponse(BaseModel):
    total: int
    products: List[AnomalyProductItem]


@router.get(
    "/api/v1/anomaly/summary",
    response_model=SummaryResponse,
    summary="Get anomaly detection summary",
    description="Returns aggregate inventory health KPIs across all products.",
)
async def get_anomaly_summary():
    try:
        engine = await asyncio.to_thread(get_engine)
        summary_data = engine.get_summary()
        return SummaryResponse(**summary_data)
    except RuntimeError as exc:
        raise HTTPException(
            status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
            detail=str(exc),
        )


@router.get(
    "/api/v1/anomaly/products",
    response_model=AnomalyProductListResponse,
    summary="List all products with basic anomaly status",
    description="Returns a list of all products with their movement category, seasonality, and backorder risk.",
)
async def list_anomaly_products():
    try:
        engine = await asyncio.to_thread(get_engine)
        df = engine.combined_df
        if df is None:
            raise HTTPException(
                status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
                detail="Analytics engine not fitted.",
            )
        
        products = []
        for _, r in df.iterrows():
            code = str(r["product_code"])
            # Map code to UUID if it's one of the 5 core products
            if code in CODE_TO_UUID:
                uuid_str = CODE_TO_UUID[code]
                name_str = UUID_TO_NAME[uuid_str]
                products.append(
                    AnomalyProductItem(
                        product_code=uuid_str,
                        item_name=name_str,
                        movement_category=str(r["movement_category"]),
                        seasonality_label=str(r.get("seasonality_label", "Insufficient Data")),
                        backorder_risk_flag=int(r.get("backorder_risk_flag", 0)),
                        backorder_risk_proba=round(float(r.get("backorder_risk_proba", 0.0)), 4),
                        stock_cover_weeks=round(float(r.get("stock_cover_weeks", 0.0)), 4),
                    )
                )
            else:
                products.append(
                    AnomalyProductItem(
                        product_code=code,
                        item_name=str(r["item_name"]),
                        movement_category=str(r["movement_category"]),
                        seasonality_label=str(r.get("seasonality_label", "Insufficient Data")),
                        backorder_risk_flag=int(r.get("backorder_risk_flag", 0)),
                        backorder_risk_proba=round(float(r.get("backorder_risk_proba", 0.0)), 4),
                        stock_cover_weeks=round(float(r.get("stock_cover_weeks", 0.0)), 4),
                    )
                )
        
        return AnomalyProductListResponse(
            total=len(products),
            products=products,
        )
    except Exception as exc:
        logger.error(f"Error listing anomaly products: {exc}")
        raise HTTPException(
            status_code=status.HTTP_500_INTERNAL_SERVER_ERROR,
            detail=str(exc),
        )


@router.get(
    "/api/v1/anomaly/products/{product_code}",
    response_model=ProductDetailResponse,
    summary="Get anomaly details for a single product",
    description="Returns full historical sales stats merged with turnover, seasonality, and backorder risk parameters.",
    responses={404: {"description": "Product not found"}},
)
async def get_anomaly_product_detail(product_code: str):
    lookup_code = product_code
    if product_code in UUID_TO_CODE:
        lookup_code = UUID_TO_CODE[product_code]
        
    try:
        full = await asyncio.to_thread(get_preprocessed)
        engine = await asyncio.to_thread(get_engine)
        
        try:
            info = get_product_info(lookup_code, full)
        except ValueError as exc:
            raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail=str(exc))
            
        try:
            result = engine.get_product_result(lookup_code)
        except ValueError as exc:
            raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail=str(exc))
            
        # Return details mapped to UUID and English name if applicable
        res_code = product_code
        res_name = info["item_name"]
        if product_code in UUID_TO_CODE or lookup_code in CODE_TO_UUID:
            res_code = product_code if product_code in UUID_TO_CODE else CODE_TO_UUID[lookup_code]
            res_name = UUID_TO_NAME[res_code]
            
        return ProductDetailResponse(
            product_code=res_code,
            item_name=res_name,
            total_weeks=info["total_weeks"],
            active_weeks=info["active_weeks"],
            activity_rate=info["activity_rate"],
            is_intermittent=info["is_intermittent"],
            avg_weekly_qty=info["avg_weekly_qty"],
            max_weekly_qty=info["max_weekly_qty"],
            total_qty_sold=info["total_qty_sold"],
            first_sale_week=info["first_sale_week"],
            last_sale_week=info["last_sale_week"],
            movement_category=result["turnover"]["movement_category"],
            seasonality_label=result["seasonality"]["seasonality_label"],
            backorder_risk_flag=result["backorder"]["backorder_risk_flag"],
            backorder_risk_proba=result["backorder"]["backorder_risk_proba"],
        )
    except HTTPException:
        raise
    except Exception as exc:
        logger.error(f"Error fetching product anomaly details: {exc}")
        raise HTTPException(
            status_code=status.HTTP_500_INTERNAL_SERVER_ERROR,
            detail=str(exc),
        )
