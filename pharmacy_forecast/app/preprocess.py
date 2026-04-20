"""
preprocess.py
─────────────
Loads the raw pharmacy sales Excel file, cleans it, and builds a
contiguous weekly time-series per product ready for Chronos-2.

Pipeline
────────
load_raw()  →  clean()  →  aggregate_weekly()  →  build_full_weekly_series()
                                                          ↓
                                               get_product_series(code)
"""

import logging
from pathlib import Path

import numpy as np
import pandas as pd

logger = logging.getLogger(__name__)

# ── Path ──────────────────────────────────────────────────────────────────────
DATA_PATH = Path(__file__).parent.parent / "data" / "sales.xlsx"


# ── Step 1 – Load ─────────────────────────────────────────────────────────────
def load_raw(path: Path = DATA_PATH) -> pd.DataFrame:
    df = pd.read_excel(path)
    logger.info("Loaded raw data: %s rows", len(df))
    return df


# ── Step 2 – Clean ────────────────────────────────────────────────────────────
def clean(df: pd.DataFrame) -> pd.DataFrame:
    """
    • Parse date column
    • Drop rows missing product_code, qty, or date
    • Remove zero / negative quantities (data-entry errors)
    • Normalise string columns
    """
    df = df.copy()

    # Dates
    df["date"] = pd.to_datetime(df["date"], errors="coerce")
    before = len(df)
    df = df.dropna(subset=["date"])
    logger.info("Dropped %d rows with unparseable dates", before - len(df))

    # String normalisation
    df["product_code"] = df["product_code"].astype(str).str.strip()
    df["item_id"]      = df["item_id"].astype(str).str.strip()

    # Remove invalid quantities
    df = df[df["qty"].notna() & (df["qty"] > 0)].copy()

    # Remove sentinel/null product codes
    df = df[~df["product_code"].isin(["", "nan", "NaN", "None"])].copy()

    logger.info("Clean dataset: %d rows, %d unique products",
                len(df), df["product_code"].nunique())
    return df


# ── Step 3 – Weekly aggregation ───────────────────────────────────────────────
def aggregate_weekly(df: pd.DataFrame) -> pd.DataFrame:
    """
    Sum qty per (product_code, item_id, ISO week).
    Returns long-format with columns:
        product_code | item_id | week_start | qty_sold
    """
    df = df.copy()
    # Anchor every date to the Monday of its ISO week
    df["week_start"] = df["date"] - pd.to_timedelta(df["date"].dt.weekday, unit="D")
    df["week_start"] = df["week_start"].dt.normalize()   # strip time component

    weekly = (
        df.groupby(["product_code", "item_id", "week_start"], as_index=False)["qty"]
        .sum()
        .rename(columns={"qty": "qty_sold"})
    )
    return weekly


# ── Step 4 – Fill gaps ────────────────────────────────────────────────────────
def build_full_weekly_series(weekly: pd.DataFrame) -> pd.DataFrame:
    """
    For each product, fill missing weeks with 0 so the series is contiguous.
    Chronos-2 requires no gaps.
    """
    all_weeks  = pd.date_range(
        start=weekly["week_start"].min(),
        end=weekly["week_start"].max(),
        freq="W-MON",
    )
    products   = weekly[["product_code", "item_id"]].drop_duplicates()
    full_index = products.merge(
        pd.DataFrame({"week_start": all_weeks}), how="cross"
    )
    full = full_index.merge(
        weekly, on=["product_code", "item_id", "week_start"], how="left"
    )
    full["qty_sold"] = full["qty_sold"].fillna(0.0)
    full = full.sort_values(["product_code", "week_start"]).reset_index(drop=True)
    logger.info("Full weekly matrix: %d rows", len(full))
    return full


# ── Helpers ───────────────────────────────────────────────────────────────────
def get_product_series(product_code: str, full: pd.DataFrame) -> pd.Series:
    """
    1-D pd.Series of weekly qty_sold indexed by week_start for one product.
    Raises ValueError if not found.
    """
    sub = full[full["product_code"] == product_code]
    if sub.empty:
        raise ValueError(f"Product '{product_code}' not found in dataset.")
    return sub.set_index("week_start")["qty_sold"].sort_index()


def get_product_info(product_code: str, full: pd.DataFrame) -> dict:
    sub = full[full["product_code"] == product_code]
    if sub.empty:
        raise ValueError(f"Product '{product_code}' not found.")
    s = sub["qty_sold"]
    return {
        "product_code":    product_code,
        "item_name":       sub["item_id"].iloc[0],
        "total_weeks":     int(len(s)),
        "avg_weekly_qty":  round(float(s.mean()), 2),
        "max_weekly_qty":  round(float(s.max()),  2),
        "total_qty_sold":  round(float(s.sum()),  2),
        "first_sale_week": str(sub["week_start"].min().date()),
        "last_sale_week":  str(sub["week_start"].max().date()),
    }


def get_all_products(full: pd.DataFrame) -> list[dict]:
    return (
        full[["product_code", "item_id"]]
        .drop_duplicates()
        .rename(columns={"item_id": "item_name"})
        .sort_values("product_code")
        .to_dict(orient="records")
    )


# ── Module-level cache (loaded once at startup) ────────────────────────────────
_cache: dict = {}


def get_preprocessed() -> pd.DataFrame:
    if "full" not in _cache:
        raw    = load_raw()
        clean_ = clean(raw)
        weekly = aggregate_weekly(clean_)
        _cache["full"] = build_full_weekly_series(weekly)
    return _cache["full"]
