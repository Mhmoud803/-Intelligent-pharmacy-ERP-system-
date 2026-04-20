import { useEffect, useMemo, useState } from 'react';
import {
  Brain,
  AlertCircle,
  Loader2,
  Activity,
  ShoppingCart,
  Boxes,
} from 'lucide-react';
import {
  forecastAPI,
  type ForecastHealthResponse,
  type ForecastProductItem,
  type ForecastResponse,
} from '../services/api';

function getErrorMessage(err: any): string {
  if (typeof err === 'string') return err;
  return err?.message || err?.error || 'حدث خطأ غير متوقع';
}

export function AIForecasting() {
  const [health, setHealth] = useState<ForecastHealthResponse | null>(null);
  const [products, setProducts] = useState<ForecastProductItem[]>([]);
  const [selectedProductCode, setSelectedProductCode] = useState('');
  const [weeksAhead, setWeeksAhead] = useState(4);
  const [currentStock, setCurrentStock] = useState(0);
  const [safetyStockWeeks, setSafetyStockWeeks] = useState(1);
  const [forecastResult, setForecastResult] = useState<ForecastResponse | null>(null);
  const [loading, setLoading] = useState(true);
  const [forecasting, setForecasting] = useState(false);
  const [loadError, setLoadError] = useState<string | null>(null);
  const [forecastError, setForecastError] = useState<string | null>(null);

  useEffect(() => {
    let cancelled = false;
    (async () => {
      try {
        setLoading(true);
        setLoadError(null);
        const [healthResponse, productsResponse] = await Promise.all([
          forecastAPI.health(),
          forecastAPI.getProducts(),
        ]);

        if (!cancelled) {
          setHealth(healthResponse);
          setProducts(productsResponse.products || []);
          if (productsResponse.products?.length > 0) {
            setSelectedProductCode(productsResponse.products[0].product_code);
          } else {
            setSelectedProductCode('');
          }
        }
      } catch (err: any) {
        if (!cancelled) setLoadError(getErrorMessage(err));
      } finally {
        if (!cancelled) setLoading(false);
      }
    })();
    return () => {
      cancelled = true;
    };
  }, []);

  const selectedProductName = useMemo(
    () => products.find((p) => p.product_code === selectedProductCode)?.item_name || '',
    [products, selectedProductCode]
  );

  const runForecast = async () => {
    if (!selectedProductCode) return;
    try {
      setForecasting(true);
      setForecastError(null);
      const result = await forecastAPI.forecast({
        product_code: selectedProductCode,
        weeks_ahead: weeksAhead,
        current_stock: currentStock,
        safety_stock_weeks: safetyStockWeeks,
      });
      setForecastResult(result);
    } catch (err: any) {
      setForecastError(getErrorMessage(err));
    } finally {
      setForecasting(false);
    }
  };

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-gray-900 mb-2 flex items-center gap-2">
          <Brain className="w-7 h-7 text-purple-600" />
          التنبّؤ الذكي (AI)
        </h1>
        <p className="text-gray-600">
          توقّعات الطلب والتنبّؤ بمستويات المخزون بالذكاء الاصطناعي
        </p>
      </div>

      {loading ? (
        <div className="flex flex-col items-center justify-center py-16 text-gray-400">
          <Loader2 className="w-10 h-10 animate-spin mb-3" />
          <p className="text-lg">جاري التحميل...</p>
        </div>
      ) : loadError ? (
        <div className="bg-white rounded-2xl shadow-lg p-10 text-center">
          <AlertCircle className="w-10 h-10 text-red-500 mx-auto mb-3" />
          <p className="text-lg font-medium text-gray-900">تعذّر تحميل بيانات خدمة التنبؤ</p>
          <p className="text-sm text-gray-500 mt-1">{loadError}</p>
        </div>
      ) : (
        <>
          <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
            <BaselineCard
              icon={<Activity className="w-6 h-6 text-blue-600" />}
              bg="bg-blue-100"
              label="حالة الخدمة"
              value={health?.status === 'ok' ? 'جاهزة' : 'غير متاحة'}
            />
            <BaselineCard
              icon={<Boxes className="w-6 h-6 text-purple-600" />}
              bg="bg-purple-100"
              label="عدد المنتجات المتاحة"
              value={health?.products ?? products.length}
            />
            <BaselineCard
              icon={<ShoppingCart className="w-6 h-6 text-green-600" />}
              bg="bg-green-100"
              label="النموذج"
              value={health?.model || '-'}
            />
          </div>

          <div className="bg-white rounded-2xl shadow-lg p-6 space-y-4">
            <h3 className="text-lg font-semibold text-gray-900">تشغيل تنبؤ جديد</h3>
            {forecastError && (
              <div className="rounded-lg border border-red-200 bg-red-50 px-3 py-2 text-sm text-red-700">
                تعذّر تنفيذ التنبؤ: {forecastError}
              </div>
            )}
            <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
              <div>
                <label className="block text-sm text-gray-600 mb-1">المنتج</label>
                <select
                  className="w-full border border-gray-300 rounded-lg px-3 py-2"
                  value={selectedProductCode}
                  onChange={(e) => setSelectedProductCode(e.target.value)}
                  disabled={products.length === 0}
                >
                  <option value="">
                    {products.length === 0 ? 'لا توجد منتجات متاحة للتنبؤ' : 'اختر المنتج'}
                  </option>
                  {products.map((product) => (
                    <option key={product.product_code} value={product.product_code}>
                      {product.item_name} ({product.product_code})
                    </option>
                  ))}
                </select>
              </div>
              <div>
                <label className="block text-sm text-gray-600 mb-1">الأسابيع القادمة</label>
                <input
                  type="number"
                  min={1}
                  max={26}
                  className="w-full border border-gray-300 rounded-lg px-3 py-2"
                  value={weeksAhead}
                  onChange={(e) => setWeeksAhead(Number(e.target.value))}
                />
              </div>
              <div>
                <label className="block text-sm text-gray-600 mb-1">المخزون الحالي</label>
                <input
                  type="number"
                  min={0}
                  className="w-full border border-gray-300 rounded-lg px-3 py-2"
                  value={currentStock}
                  onChange={(e) => setCurrentStock(Number(e.target.value))}
                />
              </div>
              <div>
                <label className="block text-sm text-gray-600 mb-1">أسابيع مخزون الأمان</label>
                <input
                  type="number"
                  min={0}
                  max={8}
                  step={0.1}
                  className="w-full border border-gray-300 rounded-lg px-3 py-2"
                  value={safetyStockWeeks}
                  onChange={(e) => setSafetyStockWeeks(Number(e.target.value))}
                />
              </div>
            </div>
            <button
              className="px-4 py-2 rounded-lg bg-purple-600 text-white hover:bg-purple-700 disabled:opacity-50"
              onClick={runForecast}
              disabled={forecasting || !selectedProductCode}
            >
              {forecasting ? 'جاري التنبؤ...' : 'تشغيل التنبؤ'}
            </button>
          </div>

          {forecastResult && (
            <div className="bg-white rounded-2xl shadow-lg p-6 space-y-4">
              <h3 className="text-lg font-semibold text-gray-900">
                النتيجة: {forecastResult.item_name} ({forecastResult.product_code})
              </h3>
              <div className="grid grid-cols-1 md:grid-cols-4 gap-4">
                <Metric title="إجمالي التنبؤ" value={forecastResult.total_forecast} />
                <Metric title="مخزون الأمان" value={forecastResult.safety_stock} />
                <Metric title="المخزون الحالي" value={forecastResult.current_stock} />
                <Metric title="الكمية المقترحة للطلب" value={forecastResult.recommended_order} />
              </div>

              <div className="overflow-x-auto">
                <table className="w-full text-sm">
                  <thead>
                    <tr className="text-right border-b">
                      <th className="py-2">الأسبوع</th>
                      <th className="py-2">التنبؤ</th>
                      <th className="py-2">النطاق 80%</th>
                      <th className="py-2">النطاق 95%</th>
                    </tr>
                  </thead>
                  <tbody>
                    {forecastResult.weeks_forecast.map((week) => (
                      <tr key={week.week} className="border-b">
                        <td className="py-2">{week.week}</td>
                        <td className="py-2">{week.forecast}</td>
                        <td className="py-2">
                          {week.lower_80} - {week.upper_80}
                        </td>
                        <td className="py-2">
                          {week.lower_95} - {week.upper_95}
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
              <p className="text-xs text-gray-500">
                المنتج المحدد: {selectedProductName || forecastResult.item_name}
              </p>
            </div>
          )}
          {!forecastResult && !forecastError && (
            <div className="text-sm text-gray-500">
              اختر منتجًا واضغط "تشغيل التنبؤ" لعرض الكمية المقترحة للطلب.
            </div>
          )}
        </>
      )}
    </div>
  );
}

function BaselineCard({
  icon,
  bg,
  label,
  value,
}: {
  icon: React.ReactNode;
  bg: string;
  label: string;
  value: number | string;
}) {
  return (
    <div className="bg-white rounded-2xl p-6 shadow-lg">
      <div className="flex items-center gap-3">
        <div className={`p-3 rounded-xl ${bg}`}>{icon}</div>
        <div>
          <div className="text-sm text-gray-600">{label}</div>
          <div className="text-2xl font-bold text-gray-900">{value}</div>
        </div>
      </div>
    </div>
  );
}

function Metric({ title, value }: { title: string; value: number }) {
  return (
    <div className="border rounded-xl p-4">
      <div className="text-sm text-gray-600">{title}</div>
      <div className="text-xl font-bold text-gray-900">{value}</div>
    </div>
  );
}
