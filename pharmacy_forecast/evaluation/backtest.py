import numpy as np
import pandas as pd
from app.preprocess import get_preprocessed, get_product_series
from app.forecaster import forecast_product

def backtest_product(product_code: str, test_weeks: int = 4) -> dict:
    """
    تاخد تاريخ المنتج، تخبي آخر test_weeks أسابيع،
    تشوف الموديل يتنبأ بيهم صح ولا لأ.
    """
    full   = get_preprocessed()
    series = get_product_series(product_code, full)

    if len(series) < test_weeks + 4:
        raise ValueError("مفيش داتا كافية للـ backtesting")


    train  = series.iloc[:-test_weeks].values.astype(np.float32)
    actual = series.iloc[-test_weeks:].values.astype(np.float32)


    result = forecast_product(
        history=train,
        prediction_length=test_weeks,
        safety_stock_weeks=0,
        current_stock=0,
    )

    forecast = np.array(result["forecast"])
    lower_80 = np.array(result["lower_80"])
    upper_80 = np.array(result["upper_80"])

    
    mae  = float(np.mean(np.abs(forecast - actual)))
    rmse = float(np.sqrt(np.mean((forecast - actual) ** 2)))

   
    mask = actual > 0
    mape = float(np.mean(np.abs((forecast[mask] - actual[mask]) / actual[mask])) * 100) if mask.any() else None

    
    coverage = float(np.mean((actual >= lower_80) & (actual <= upper_80)) * 100)

    return {
        "product_code": product_code,
        "test_weeks":   test_weeks,
        "mae":          round(mae,  2),
        "rmse":         round(rmse, 2),
        "mape":         round(mape, 2) if mape else None,
        "coverage_80":  round(coverage, 2),
        "actual":       actual.tolist(),
        "forecast":     forecast.tolist(),
        "lower_80":     lower_80.tolist(),
        "upper_80":     upper_80.tolist(),
    }


def backtest_all(test_weeks: int = 4, min_history: int = 12) -> pd.DataFrame:
    full     = get_preprocessed()
    products = full["product_code"].unique()
    results  = []

    for code in products:
        series = get_product_series(code, full)

        
        if len(series) < min_history + test_weeks:
            continue

        
        if series.mean() < 1.0:
            continue

        try:
            r = backtest_product(code, test_weeks)
            results.append(r)
        except Exception:
            continue

    return pd.DataFrame(results)


def print_summary(df: pd.DataFrame):
    print("=" * 45)
    print(f"evaluated products: {len(df)}")
    print(f"MAE :             {df['mae'].mean():.2f}")
    print(f"RMSE :             {df['rmse'].mean():.2f}")
    print(f"MAPE :             {df['mape'].mean():.1f}%")
    print(f"Coverage 80%:           {df['coverage_80'].mean():.1f}%")
    print("=" * 45)