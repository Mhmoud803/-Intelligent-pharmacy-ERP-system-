"""
app/preprocess.py
─────────────────
Loads raw pharmacy sales Excel, cleans it, and builds
the weekly matrix used by all three analytics components.

Fixes applied (identical to Demand Forecasting pipeline)
─────────────────────────────────────────────────────────
1. Cold Start    : each product's series starts from its OWN first sale week
2. Clip negatives: weekly net qty clipped to 0 (returns > sales → 0)
3. Winsorization : per-product 99th percentile cap on weekly spikes
4. Strip → Box   : 1 strip = 1/3 box unit conversion
"""

import logging
from pathlib import Path

import numpy as np
import pandas as pd

logger = logging.getLogger(__name__)

DATA_PATH         = Path(__file__).parent.parent / "data" / "sales.xlsx"
KAGGLE_PATH       = Path(__file__).parent.parent / "data" / "kaggle_backorder.csv"
MIN_ACTIVITY_RATE = 0.10
WINSOR_PERCENTILE = 99


# ── Raw loading ────────────────────────────────────────────────────────────────
def load_raw(path: Path = DATA_PATH) -> pd.DataFrame:
    df = pd.read_excel(path)
    logger.info("Loaded raw data: %d rows", len(df))
    return df


# ── Cleaning ───────────────────────────────────────────────────────────────────
def clean(df: pd.DataFrame) -> pd.DataFrame:
    df = df.copy()
    df["date"]         = pd.to_datetime(df["date"], errors="coerce")
    df["product_code"] = df["product_code"].astype(str).str.strip()
    df["item_id"]      = df["item_id"].astype(str).str.strip()
    df["unit"]         = df["unit"].astype(str).str.strip()
    df = df.dropna(subset=["date"])

    # Returns → negative qty
    df.loc[df["return_flag"] == 1, "qty"] = (
        df.loc[df["return_flag"] == 1, "qty"] * -1
    )

    # Strip → Box  (1 strip = 1/3 box)
    mask = df["unit"] == "شريط"
    df.loc[mask, "qty"]  = df.loc[mask, "qty"] / 3
    df.loc[mask, "unit"] = "علبة"

    df = df[df["qty"].notna() & (df["qty"] != 0)].copy()
    df = df[~df["product_code"].isin(["", "nan", "NaN", "None"])].copy()

    logger.info("Clean: %d rows, %d products", len(df), df["product_code"].nunique())
    return df


# ── Weekly aggregation ─────────────────────────────────────────────────────────
def aggregate_weekly(df: pd.DataFrame) -> pd.DataFrame:
    df = df.copy()
    df["week_start"] = df["date"] - pd.to_timedelta(df["date"].dt.weekday, unit="D")
    df["week_start"] = df["week_start"].dt.normalize()

    weekly = (
        df.groupby(["product_code", "week_start"], as_index=False)["qty"]
        .sum()
        .rename(columns={"qty": "qty_sold"})
    )

    # Fix 2: clip negatives
    weekly["qty_sold"] = weekly["qty_sold"].clip(lower=0.0)

    # Fix 3: winsorization per product
    weekly["qty_sold"] = weekly.groupby("product_code")["qty_sold"].transform(
        lambda s: s.clip(upper=s.quantile(WINSOR_PERCENTILE / 100))
        if s.quantile(WINSOR_PERCENTILE / 100) > 0 else s
    )

    logger.info("Weekly aggregation: %d rows", len(weekly))
    return weekly


# ── Full contiguous weekly series (Cold-Start fix) ─────────────────────────────
def build_full_weekly_series(
    weekly: pd.DataFrame, df_raw: pd.DataFrame
) -> pd.DataFrame:
    """
    Build contiguous weekly series per product.
    Fix 1 — Cold Start: each product starts from its OWN first sale week.
    """
    names = (
        df_raw[["product_code", "item_id"]]
        .drop_duplicates(subset=["product_code"])
        .rename(columns={"item_id": "item_name"})
    )

    global_end = weekly["week_start"].max()

    first_sale = (
        weekly.groupby("product_code")["week_start"]
        .min()
        .reset_index()
        .rename(columns={"week_start": "first_sale_week"})
    )

    parts = []
    for _, row in first_sale.iterrows():
        code       = row["product_code"]
        prod_start = row["first_sale_week"]
        weeks      = pd.date_range(start=prod_start, end=global_end, freq="W-MON")
        index_df   = pd.DataFrame({"product_code": code, "week_start": weeks})
        prod_sales = weekly[weekly["product_code"] == code]
        merged     = index_df.merge(
            prod_sales, on=["product_code", "week_start"], how="left"
        )
        merged["qty_sold"] = merged["qty_sold"].fillna(0.0)
        parts.append(merged)

    full = pd.concat(parts, ignore_index=True)
    full = full.merge(names, on="product_code", how="left")
    full = full.sort_values(["product_code", "week_start"]).reset_index(drop=True)
    logger.info("Full weekly matrix: %d rows", len(full))
    return full


# ── Per-product helpers ────────────────────────────────────────────────────────
def get_product_series(product_code: str, full: pd.DataFrame) -> pd.Series:
    sub = full[full["product_code"] == product_code]
    if sub.empty:
        raise ValueError(f"Product '{product_code}' not found.")
    return sub.set_index("week_start")["qty_sold"].sort_index()


def get_product_info(product_code: str, full: pd.DataFrame) -> dict:
    sub = full[full["product_code"] == product_code]
    if sub.empty:
        raise ValueError(f"Product '{product_code}' not found.")
    s = sub["qty_sold"]
    active_weeks  = int((s > 0).sum())
    activity_rate = round(active_weeks / len(s), 4) if len(s) > 0 else 0.0
    return {
        "product_code":    product_code,
        "item_name":       sub["item_name"].iloc[0],
        "total_weeks":     int(len(s)),
        "active_weeks":    active_weeks,
        "activity_rate":   activity_rate,
        "is_intermittent": activity_rate < MIN_ACTIVITY_RATE,
        "avg_weekly_qty":  round(float(s.mean()), 2),
        "max_weekly_qty":  round(float(s.max()),  2),
        "total_qty_sold":  round(float(s.sum()),  2),
        "first_sale_week": str(sub["week_start"].min().date()),
        "last_sale_week":  str(sub["week_start"].max().date()),
    }


def get_all_products(full: pd.DataFrame) -> list[dict]:
    return (
        full[["product_code", "item_name"]]
        .drop_duplicates()
        .sort_values("product_code")
        .to_dict(orient="records")
    )


# ── Memory cache ───────────────────────────────────────────────────────────────
_cache: dict = {}


def get_preprocessed() -> pd.DataFrame:
    """Returns the full weekly DataFrame. Cached after first call."""
    if "full" not in _cache:
        raw            = load_raw()
        cleaned        = clean(raw)
        weekly         = aggregate_weekly(cleaned)
        _cache["full"] = build_full_weekly_series(weekly, cleaned)
    return _cache["full"]
