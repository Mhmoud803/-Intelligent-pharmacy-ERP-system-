import apiClient from './client';

/**
 * demand-forecast.ts
 * ──────────────────
 * API client for the AI Demand Forecasting feature.
 *
 * Endpoint:  POST /api/inventory/forecast   (proxied by the Spring Boot
 *            backend to the Chronos-2 FastAPI microservice).
 *
 * A mock-mode switch is included so the UI can be exercised without a
 * live backend. Mock mode is enabled when either:
 *   - `VITE_FORECAST_USE_MOCK=true` (at build-time), or
 *   - the `useMock` flag is passed explicitly to `runForecast(...)`.
 */

// ── Request / response contracts (snake_case to match the API) ───────────────
export interface ForecastRequest {
  productId: number;
  inventoryId: number;
  weeks_ahead: number;
  safety_stock_weeks: number;
}

// Autocomplete item — returned by `GET /api/inventory/forecast/products`.
// The model exposes both the internal code ("S3") and the Arabic display
// name ("سرنجة 3سم ماسكو"). The UI shows the name; the code is what
// actually gets sent to the forecast endpoint.
export interface ForecastProductItem {
  product_code: string;
  item_name: string;
}

export interface ForecastProductList {
  total: number;
  products: ForecastProductItem[];
}

export interface WeekForecast {
  week: number;
  forecast: number;
  lower_80: number;
  upper_80: number;
  lower_95: number;
  upper_95: number;
}

export interface ForecastResponse {
  product_code: string;
  item_name: string;
  weeks_forecast: WeekForecast[];
  total_forecast: number;
  safety_stock: number;
  current_stock: number;
  recommended_order: number;
  history_weeks: number;
  avg_weekly_demand: number;
}

// ── Mock-mode flag ───────────────────────────────────────────────────────────
export const FORECAST_USE_MOCK_ENV: boolean =
  String((import.meta as any).env?.VITE_FORECAST_USE_MOCK).toLowerCase() === 'true';

// ── Realistic mock matching the exact API response shape ─────────────────────
function buildMockForecast(req: ForecastRequest): ForecastResponse {
  const weeks = Math.max(1, Math.min(26, req.weeks_ahead || 4));
  // Seed the "point estimate" off a realistic trailing average so the numbers
  // look plausible for the chosen product.
  const avg = 33.31;
  const weeks_forecast: WeekForecast[] = Array.from({ length: weeks }).map((_, i) => {
    // Tiny sinusoidal variation around the average to mimic real forecasts.
    const point = Math.max(0, Math.round((avg + Math.sin(i + 1) * 4) * 10) / 10);
    return {
      week: i + 1,
      forecast: point,
      lower_80: Math.max(0, Math.round((point - 8) * 10) / 10),
      upper_80: Math.round((point + 8) * 10) / 10,
      lower_95: Math.max(0, Math.round((point - 14) * 10) / 10),
      upper_95: Math.round((point + 14) * 10) / 10,
    };
  });

  const total_forecast =
    Math.round(weeks_forecast.reduce((s, w) => s + w.forecast, 0) * 100) / 100;
  const safety_stock =
    Math.round((req.safety_stock_weeks ?? 1) * avg * 100) / 100;
  const recommended_order = Math.max(
    0,
    Math.round((total_forecast + safety_stock - 15.0) * 100) / 100, // Hardcoded fallback current_stock = 15.0 for mock
  );

  // In mock mode, we fake a product_code since we only receive productId.
  const mockProductCode = `SKU-${req.productId}`;
  const matched = MOCK_PRODUCTS.find((p) => p.product_code === mockProductCode);

  return {
    product_code: mockProductCode,
    item_name: matched?.item_name ?? 'منتج تجريبي',
    weeks_forecast,
    total_forecast,
    safety_stock,
    current_stock: 15.0, // Hardcoded fallback current_stock
    recommended_order,
    history_weeks: 26,
    avg_weekly_demand: avg,
  };
}

// ── Mock product catalogue ──────────────────────────────────────────────────
// Matches the structure the backend returns. Keep it small — the real list
// in sales.xlsx has ~1,580 products; this is only used in mock mode.
const MOCK_PRODUCTS: ForecastProductItem[] = [
  { product_code: 'S3',    item_name: 'سرنجة 3سم ماسكو' },
  { product_code: 'S5',    item_name: 'سرنجة 5سم' },
  { product_code: 'S10',   item_name: 'سرنجة 10سم' },
  { product_code: '20039', item_name: 'ديكساميثازون 5 امبول المهن' },
  { product_code: '10021', item_name: 'باراسيتامول 500 مجم أقراص' },
  { product_code: '10045', item_name: 'أموكسيسيلين 500 مجم كبسولات' },
  { product_code: '10078', item_name: 'سيفترياكسون 1 جم فيال' },
  { product_code: '10092', item_name: 'أوميبرازول 20 مجم كبسولات' },
  { product_code: '10103', item_name: 'سالبوتامول بخاخة' },
  { product_code: '10150', item_name: 'لوراتادين 10 مجم أقراص' },
];

/**
 * Extract the most meaningful Arabic-safe error message from an axios error.
 * The Spring backend wraps upstream errors as
 *   { message, upstreamBody }
 * but for unreached upstreams or other failures it falls back to a
 * default-error-attributes body with just `error`/`status`.
 */
function extractErrorMessage(err: any, fallback: string): string {
  const data = err?.response?.data;
  if (data) {
    if (typeof data === 'string') return data;
    if (data.message) return data.message;
    if (data.detail)  return data.detail;
    if (data.error)   return `${data.status ?? ''} ${data.error}`.trim();
    if (data.upstreamBody) {
      try {
        const parsed =
          typeof data.upstreamBody === 'string'
            ? JSON.parse(data.upstreamBody)
            : data.upstreamBody;
        return parsed.detail || parsed.message || String(data.upstreamBody);
      } catch {
        return String(data.upstreamBody);
      }
    }
  }
  if (err?.code === 'ERR_NETWORK') {
    return 'تعذّر الاتصال بالخادم. تأكّد من أن الخدمة تعمل على المنفذ 8080.';
  }
  return err?.message || fallback;
}

// ── Public API ───────────────────────────────────────────────────────────────
export const demandForecastApi = {
  /**
   * List the products the AI model knows about.
   * Used by the UI autocomplete so the user can pick by Arabic name
   * while we send the code to the model.
   */
  listProducts: async (useMock?: boolean): Promise<ForecastProductItem[]> => {
    const shouldMock = useMock ?? FORECAST_USE_MOCK_ENV;
    if (shouldMock) {
      await new Promise((resolve) => setTimeout(resolve, 250));
      return MOCK_PRODUCTS;
    }

    try {
      const { data } = await apiClient.get<ForecastProductList>(
        '/inventory/forecast/products',
      );
      return data?.products ?? [];
    } catch (err) {
      throw new Error(
        extractErrorMessage(err, 'تعذّر تحميل قائمة المنتجات من النموذج.'),
      );
    }
  },

  /**
   * Run a demand forecast.
   * @param request     Exactly the payload the backend expects (snake_case).
   * @param useMock     When true, bypass the network and return realistic mock
   *                    data shaped like the real response. When omitted, falls
   *                    back to the env-var switch.
   */
  runForecast: async (
    request: ForecastRequest,
    useMock?: boolean,
  ): Promise<ForecastResponse> => {
    const shouldMock = useMock ?? FORECAST_USE_MOCK_ENV;

    if (shouldMock) {
      // Simulate a realistic AI latency so spinners and skeletons are visible.
      await new Promise((resolve) => setTimeout(resolve, 900));
      return buildMockForecast(request);
    }

    try {
      const { data } = await apiClient.post<ForecastResponse>(
        '/inventory/forecast',
        request,
      );
      return data;
    } catch (err) {
      throw new Error(
        extractErrorMessage(
          err,
          'تعذّر تشغيل التنبؤ. تأكّد من أن خدمة النموذج تعمل على المنفذ 8000.',
        ),
      );
    }
  },

  /**
   * Request warehouse replenishment based on forecast
   */
  requestForecastReplenishment: async (productId: number, suggestedQty: number, locationId: number): Promise<void> => {
    try {
      await apiClient.post('/inventory/forecast/replenish', {
        productId,
        suggestedQty,
        locationId
      });
    } catch (err) {
      throw new Error(
        extractErrorMessage(err, 'تعذّر إرسال طلب التوريد للمستودع.'),
      );
    }
  },
};
