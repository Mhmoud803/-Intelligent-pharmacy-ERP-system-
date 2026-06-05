import { useState, useEffect } from 'react';
import {
  AlertTriangle,
  ChevronLeft,
  Search,
  X,
  Package,
  TrendingUp,
  ShoppingCart,
  Loader2,
  Check,
  Activity,
  Calendar,
  Sparkles,
  ArrowRight,
  Info,
  DollarSign
} from 'lucide-react';
import { useAuth } from '../../auth/AuthContext';
import { useCreateReplenishmentRequest } from '../lib/query';
import { anomalyApi } from '../lib/api/anomaly';
import { lowStockApi } from '../lib/api/low-stock';
import type { AnomalySummary, AnomalyProductItem, AnomalyProductDetail } from '../lib/api/anomaly';

const isUuid = (str: string) => /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i.test(str);

interface AnomalyDashboardProps {
  onNavigate: (page: any, id?: string) => void;
}

export function AnomalyDashboard({ onNavigate }: AnomalyDashboardProps) {
  const { locationId: activeLocationId } = useAuth();
  const [searchText, setSearchText] = useState('');
  const [selectedMovement, setSelectedMovement] = useState<string>('');
  const [selectedSeasonality, setSelectedSeasonality] = useState<string>('');
  const [showRiskOnly, setShowRiskOnly] = useState(false);
  
  // API State
  const [summary, setSummary] = useState<AnomalySummary | null>(null);
  const [products, setProducts] = useState<AnomalyProductItem[]>([]);
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  
  // Detail Modal State
  const [selectedProductCode, setSelectedProductCode] = useState<string | null>(null);
  const [detailData, setDetailData] = useState<AnomalyProductDetail | null>(null);
  const [isLoadingDetail, setIsLoadingDetail] = useState(false);
  
  // Replenishment mutation
  const createReplenishmentMutation = useCreateReplenishmentRequest();
  const [replenishedItems, setReplenishedItems] = useState<Record<string, boolean>>({});

  useEffect(() => {
    async function loadData() {
      setIsLoading(true);
      setError(null);
      try {
        const [sumData, prodList] = await Promise.all([
          anomalyApi.getSummary(),
          anomalyApi.listProducts()
        ]);
        setSummary(sumData);
        setProducts(prodList);
      } catch (err: any) {
        setError(err.message || 'حدث خطأ أثناء تحميل تحليلات الذكاء الاصطناعي.');
      } finally {
        setIsLoading(false);
      }
    }
    loadData();
  }, []);

  // Fetch product details when selected
  useEffect(() => {
    if (!selectedProductCode) {
      setDetailData(null);
      return;
    }

    async function loadDetail() {
      setIsLoadingDetail(true);
      try {
        const detail = await anomalyApi.getProductDetails(selectedProductCode!);
        setDetailData(detail);
      } catch (err: any) {
        console.error('Failed to load product details:', err);
      } finally {
        setIsLoadingDetail(false);
      }
    }
    loadDetail();
  }, [selectedProductCode]);

  // Check existing replenishment requests for core products when product list loads
  useEffect(() => {
    if (isLoading || error || products.length === 0) return;

    async function checkExistingRequests() {
      const coreUuids = [
        "80055caa-2c8e-4449-aa59-f6433cf82e27",
        "49709d77-eb34-4360-9276-44caff6d0299",
        "88445782-cac8-417b-8496-ff0c8bc4e644",
        "9e4713a8-eabd-4978-b65b-dcdd6efd08a5",
        "a319c827-118c-45ce-aec3-905cc0bf63ce"
      ];

      const newReplenished: Record<string, boolean> = {};
      const locId = activeLocationId && isUuid(activeLocationId) ? activeLocationId : undefined;

      try {
        await Promise.all(
          coreUuids.map(async (uuid) => {
            try {
              const res = await lowStockApi.checkOpenRequest(uuid as any, locId as any);
              if (res.hasOpenRequest) {
                newReplenished[uuid] = true;
              }
            } catch (err) {
              console.error(`Failed to check replenishment request for product ${uuid}:`, err);
            }
          })
        );
        setReplenishedItems(prev => ({ ...prev, ...newReplenished }));
      } catch (err) {
        console.error('Failed to check existing replenishment requests:', err);
      }
    }

    checkExistingRequests();
  }, [products, isLoading, error, activeLocationId]);

  const handleCreateRequest = async (productId: string, suggestedQty: number) => {
    try {
      await createReplenishmentMutation.mutateAsync({
        productId: productId,
        requestedQty: suggestedQty,
        locationId: activeLocationId || undefined,
      });
      setReplenishedItems(prev => ({ ...prev, [productId]: true }));
    } catch (err) {
      console.error('Failed to create replenishment request:', err);
    }
  };

  // Filter products
  const filteredProducts = products.filter(p => {
    const matchesSearch = 
      p.item_name.toLowerCase().includes(searchText.toLowerCase()) ||
      p.product_code.toLowerCase().includes(searchText.toLowerCase());
    
    const matchesMovement = selectedMovement ? p.movement_category === selectedMovement : true;
    const matchesSeasonality = selectedSeasonality ? p.seasonality_label === selectedSeasonality : true;
    const matchesRisk = showRiskOnly ? p.backorder_risk_flag === 1 : true;

    return matchesSearch && matchesMovement && matchesSeasonality && matchesRisk;
  });

  const backorderAlerts = products.filter(p => p.backorder_risk_flag === 1 && !replenishedItems[p.product_code]);

  return (
    <div className="p-6 space-y-6 text-right" dir="rtl">
      {/* Breadcrumb */}
      <div className="flex items-center gap-2 text-sm text-gray-600">
        <span>الرئيسية</span>
        <ChevronLeft className="w-4 h-4" />
        <span>إدارة المخزون</span>
        <ChevronLeft className="w-4 h-4" />
        <span className="text-gray-900">تحليلات المخازن والنواقص بالذكاء الاصطناعي</span>
      </div>

      {/* Header */}
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-2xl mb-1 flex items-center gap-2">
            <Sparkles className="w-6 h-6 text-blue-600" />
            <span>تحليلات المخازن وتنبؤ المخاطر الذكي</span>
          </h1>
          <p className="text-gray-600">تنبؤ بفرص نفاد المخزون (Backorder) وتقييم حركة التشغيل والطلبيات عبر النموذج الذكي</p>
        </div>
      </div>

      {/* Loading State */}
      {isLoading && (
        <div className="py-24 text-center">
          <div className="inline-block w-8 h-8 border-4 border-blue-600 border-t-transparent rounded-full animate-spin"></div>
          <p className="mt-4 text-gray-600">جاري تحميل لوحة تحليلات الذكاء الاصطناعي وتجهيز النماذج...</p>
        </div>
      )}

      {/* Error State */}
      {error && (
        <div className="bg-red-50 border border-red-200 rounded-2xl p-6 text-center space-y-3">
          <AlertTriangle className="w-12 h-12 text-red-600 mx-auto" />
          <h3 className="text-lg font-bold text-red-800">تعذر تحميل بيانات الذكاء الاصطناعي</h3>
          <p className="text-red-600">{error}</p>
          <button 
            onClick={() => window.location.reload()} 
            className="px-6 py-2 bg-red-600 text-white rounded-lg hover:bg-red-700 transition"
          >
            إعادة المحاولة
          </button>
        </div>
      )}

      {/* Main Dashboard UI */}
      {!isLoading && !error && summary && (
        <>
          {/* KPI Cards */}
          <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-6">
            <div className="bg-white rounded-2xl p-6 shadow-sm border border-gray-100 flex items-center justify-between">
              <div>
                <div className="text-3xl font-bold text-gray-900 mb-1">{summary.total_products}</div>
                <div className="text-sm text-gray-500">إجمالي الأصناف الخاضعة للتحليل</div>
              </div>
              <div className="w-12 h-12 bg-blue-50 text-blue-600 rounded-xl flex items-center justify-center">
                <Package className="w-6 h-6" />
              </div>
            </div>

            <div className={`rounded-2xl p-6 shadow-sm border flex items-center justify-between transition-all duration-300 ${
              summary.at_backorder_risk > 0 
                ? 'bg-red-50 border-red-100 text-red-900 animate-pulse' 
                : 'bg-white border-gray-100'
            }`}>
              <div>
                <div className="text-3xl font-bold mb-1">{summary.at_backorder_risk}</div>
                <div className="text-sm text-gray-500">أصناف تحت خطر النفاد (Backorder)</div>
              </div>
              <div className={`w-12 h-12 rounded-xl flex items-center justify-center ${
                summary.at_backorder_risk > 0 ? 'bg-red-100 text-red-600' : 'bg-gray-50 text-gray-600'
              }`}>
                <AlertTriangle className="w-6 h-6" />
              </div>
            </div>

            <div className="bg-white rounded-2xl p-6 shadow-sm border border-gray-100 flex items-center justify-between">
              <div>
                <div className="text-3xl font-bold text-gray-900 mb-1">
                  {summary.fast_moving} <span className="text-xs text-gray-400 font-normal">سريع</span> / {summary.non_moving} <span className="text-xs text-gray-400 font-normal">راكد</span>
                </div>
                <div className="text-sm text-gray-500">أصناف سريعة ورواكد الحركة</div>
              </div>
              <div className="w-12 h-12 bg-green-50 text-green-600 rounded-xl flex items-center justify-center">
                <Activity className="w-6 h-6" />
              </div>
            </div>

            <div className="bg-white rounded-2xl p-6 shadow-sm border border-gray-100 flex items-center justify-between">
              <div>
                <div className="text-3xl font-bold text-gray-900 mb-1">{summary.seasonal}</div>
                <div className="text-sm text-gray-500">أصناف ذات طلب موسمي</div>
              </div>
              <div className="w-12 h-12 bg-orange-50 text-orange-600 rounded-xl flex items-center justify-center">
                <Calendar className="w-6 h-6" />
              </div>
            </div>
          </div>

          {/* Action Center - Priority Backorder Alerts */}
          {backorderAlerts.length > 0 && (
            <div className="bg-white rounded-2xl shadow-sm border border-red-100 overflow-hidden">
              <div className="bg-gradient-to-r from-red-50 to-white px-6 py-4 border-b border-red-100 flex items-center justify-between">
                <div className="flex items-center gap-2">
                  <AlertTriangle className="w-5 h-5 text-red-600" />
                  <h2 className="font-bold text-red-900 text-lg">مركز الإجراءات العاجلة: خطر نفاد المخزون (Backorder Risk)</h2>
                </div>
                <span className="bg-red-100 text-red-700 px-3 py-1 rounded-full text-xs font-semibold">
                  {backorderAlerts.length} تنبيه عاجل
                </span>
              </div>
              
              <div className="overflow-x-auto max-h-80">
                <table className="w-full">
                  <thead className="bg-red-50/50 text-right">
                    <tr>
                      <th className="px-6 py-3 text-xs font-semibold text-red-700">الصنف</th>
                      <th className="px-6 py-3 text-xs font-semibold text-red-700">تغطية المخزون (أسابيع)</th>
                      <th className="px-6 py-3 text-xs font-semibold text-red-700">احتمالية العجز بالذكاء الاصطناعي</th>
                      <th className="px-6 py-3 text-xs font-semibold text-red-700">الإجراء المطلوب</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-gray-100">
                    {backorderAlerts.map(alert => (
                      <tr key={alert.product_code} className="hover:bg-red-50/20 transition duration-150">
                        <td className="px-6 py-4 font-medium text-gray-900">
                          <button 
                            onClick={() => setSelectedProductCode(alert.product_code)} 
                            className="hover:underline text-blue-600 hover:text-blue-800 font-semibold"
                          >
                            {alert.item_name}
                          </button>
                          <span className="block text-xs font-mono text-gray-400 mt-1">{alert.product_code}</span>
                        </td>
                        <td className="px-6 py-4 text-gray-600 font-mono">
                          {alert.stock_cover_weeks > 50000 ? 'لا يوجد استهلاك' : `${alert.stock_cover_weeks.toFixed(1)} أسبوع`}
                        </td>
                        <td className="px-6 py-4">
                          <div className="flex items-center gap-2">
                            <div className="w-16 h-2 bg-gray-200 rounded-full overflow-hidden">
                              <div 
                                className="h-full bg-red-600" 
                                style={{ width: `${alert.backorder_risk_proba * 100}%` }}
                              />
                            </div>
                            <span className="text-red-600 font-semibold text-sm">{(alert.backorder_risk_proba * 100).toFixed(0)}%</span>
                          </div>
                        </td>
                        <td className="px-6 py-4">
                          {!isUuid(alert.product_code) ? (
                            <span className="inline-flex items-center gap-1 text-gray-500 bg-gray-50 px-3 py-1.5 rounded-lg text-xs font-medium border border-gray-200">
                              غير مسجل بالنظام
                            </span>
                          ) : replenishedItems[alert.product_code] ? (
                            <span className="inline-flex items-center gap-1 text-green-700 bg-green-50 px-3 py-1.5 rounded-lg text-xs font-medium border border-green-200">
                              <Check className="w-3.5 h-3.5" />
                              تم إرسال طلب التوريد
                            </span>
                          ) : (
                            <button
                              onClick={() => handleCreateRequest(alert.product_code, 100)}
                              disabled={createReplenishmentMutation.isPending}
                              className="inline-flex items-center gap-1.5 px-4 py-2 bg-red-600 hover:bg-red-700 text-white rounded-lg text-xs font-semibold shadow-sm transition disabled:opacity-50"
                            >
                              {createReplenishmentMutation.isPending ? (
                                <Loader2 className="w-3.5 h-3.5 animate-spin" />
                              ) : (
                                <ShoppingCart className="w-3.5 h-3.5" />
                              )}
                              طلب توريد طارئ
                            </button>
                          )}
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>
          )}

          {/* Product Inventory Classification & Analytics Table */}
          <div className="bg-white rounded-2xl shadow-sm border border-gray-100 overflow-hidden">
            <div className="p-6 border-b border-gray-100 flex flex-col md:flex-row md:items-center justify-between gap-4">
              <div>
                <h2 className="font-bold text-gray-900 text-lg">تحليلات دوران وموسمية المخزون</h2>
                <p className="text-sm text-gray-500">مراقبة سلوك دوران الأصناف ونمط الطلب لتفادي تكدس أو عجز الأصناف</p>
              </div>
              <div className="flex flex-wrap items-center gap-3">
                {/* Search */}
                <div className="relative">
                  <Search className="absolute right-3 top-1/2 -translate-y-1/2 w-4 h-4 text-gray-400" />
                  <input
                    type="text"
                    value={searchText}
                    onChange={(e) => setSearchText(e.target.value)}
                    placeholder="ابحث بالاسم أو الكود..."
                    className="pr-9 pl-3 py-2 border border-gray-200 rounded-xl focus:outline-none focus:ring-2 focus:ring-blue-500 text-sm"
                  />
                  {searchText && (
                    <button onClick={() => setSearchText('')} className="absolute left-3 top-1/2 -translate-y-1/2 text-gray-400">
                      <X className="w-4 h-4" />
                    </button>
                  )}
                </div>

                {/* Movement Class Filter */}
                <select
                  value={selectedMovement}
                  onChange={(e) => setSelectedMovement(e.target.value)}
                  className="px-3 py-2 border border-gray-200 rounded-xl focus:outline-none focus:ring-2 focus:ring-blue-500 text-sm"
                >
                  <option value="">كل سرعات الدوران</option>
                  <option value="Fast-Moving">سريع الحركة (Fast)</option>
                  <option value="Medium-Moving">متوسط الحركة (Medium)</option>
                  <option value="Slow-Moving">بطيء الحركة (Slow)</option>
                  <option value="Non-Moving">راكد (Non-Moving)</option>
                </select>

                {/* Seasonality Filter */}
                <select
                  value={selectedSeasonality}
                  onChange={(e) => setSelectedSeasonality(e.target.value)}
                  className="px-3 py-2 border border-gray-200 rounded-xl focus:outline-none focus:ring-2 focus:ring-blue-500 text-sm"
                >
                  <option value="">كل الأنماط الموسمية</option>
                  <option value="Seasonal">موسمي</option>
                  <option value="Regular">منتظم</option>
                  <option value="Insufficient Data">غير كافي للتحليل</option>
                </select>

                {/* Toggle Risk Only */}
                <label className="flex items-center gap-2 text-sm text-gray-700 cursor-pointer">
                  <input 
                    type="checkbox" 
                    checked={showRiskOnly} 
                    onChange={(e) => setShowRiskOnly(e.target.checked)}
                    className="w-4 h-4 text-blue-600 border-gray-300 rounded focus:ring-blue-500"
                  />
                  <span>تحت خطر العجز فقط</span>
                </label>
              </div>
            </div>

            {/* Table */}
            <div className="overflow-x-auto">
              <table className="w-full text-right">
                <thead className="bg-gray-50 border-b border-gray-100">
                  <tr>
                    <th className="px-6 py-4 text-sm font-semibold text-gray-600">كود الصنف</th>
                    <th className="px-6 py-4 text-sm font-semibold text-gray-600">اسم المنتج</th>
                    <th className="px-6 py-4 text-sm font-semibold text-gray-600">معدل دوران المخزون</th>
                    <th className="px-6 py-4 text-sm font-semibold text-gray-600">نمط الطلب</th>
                    <th className="px-6 py-4 text-sm font-semibold text-gray-600">خطر العجز</th>
                    <th className="px-6 py-4 text-sm font-semibold text-gray-600">تغطية الأسابيع</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-gray-100">
                  {filteredProducts.map(prod => (
                    <tr key={prod.product_code} className="hover:bg-gray-50 transition duration-150">
                      <td className="px-6 py-4 font-mono text-sm text-gray-500">{prod.product_code}</td>
                      <td className="px-6 py-4 font-medium text-gray-950">
                        <button 
                          onClick={() => setSelectedProductCode(prod.product_code)} 
                          className="hover:underline text-blue-600 hover:text-blue-800"
                        >
                          {prod.item_name}
                        </button>
                      </td>
                      <td className="px-6 py-4">
                        <span className={`px-2.5 py-1 rounded-full text-xs font-semibold ${
                          prod.movement_category === 'Fast-Moving' 
                            ? 'bg-green-100 text-green-700' 
                            : prod.movement_category === 'Medium-Moving' 
                              ? 'bg-blue-100 text-blue-700' 
                              : prod.movement_category === 'Slow-Moving' 
                                ? 'bg-orange-100 text-orange-700' 
                                : 'bg-red-100 text-red-700'
                        }`}>
                          {prod.movement_category === 'Fast-Moving' 
                            ? 'سريع الحركة' 
                            : prod.movement_category === 'Medium-Moving' 
                              ? 'متوسط الحركة' 
                              : prod.movement_category === 'Slow-Moving' 
                                ? 'بطيء الحركة' 
                                : 'راكد ميت'}
                        </span>
                      </td>
                      <td className="px-6 py-4">
                        <span className={`px-2.5 py-1 rounded-full text-xs font-semibold ${
                          prod.seasonality_label === 'Seasonal' 
                            ? 'bg-purple-100 text-purple-700' 
                            : prod.seasonality_label === 'Regular' 
                              ? 'bg-slate-100 text-slate-700' 
                              : 'bg-gray-100 text-gray-400'
                        }`}>
                          {prod.seasonality_label === 'Seasonal' 
                            ? 'موسمي' 
                            : prod.seasonality_label === 'Regular' 
                              ? 'منتظم مستقر' 
                              : 'غير كافي'}
                        </span>
                      </td>
                      <td className="px-6 py-4">
                        {prod.backorder_risk_flag === 1 ? (
                          <span className="inline-flex items-center gap-1 text-red-600 font-semibold text-sm">
                            <AlertTriangle className="w-4 h-4" />
                            مرتفع ({(prod.backorder_risk_proba * 100).toFixed(0)}%)
                          </span>
                        ) : (
                          <span className="text-green-600 text-sm">آمن ({(prod.backorder_risk_proba * 100).toFixed(0)}%)</span>
                        )}
                      </td>
                      <td className="px-6 py-4 text-gray-500 font-mono text-sm">
                        {prod.stock_cover_weeks > 50000 ? 'لا يوجد استهلاك' : `${prod.stock_cover_weeks.toFixed(1)} أسبوع`}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            
            {filteredProducts.length === 0 && (
              <div className="py-12 text-center text-gray-500">
                لا توجد منتجات تطابق الفلاتر المحددة.
              </div>
            )}
          </div>
        </>
      )}

      {/* Product Detail Modal */}
      {selectedProductCode && (
        <div className="fixed inset-0 z-50 overflow-y-auto flex items-center justify-center p-4 bg-slate-900/60 backdrop-blur-sm">
          <div className="bg-white rounded-3xl max-w-2xl w-full shadow-2xl overflow-hidden border border-slate-100 text-right" dir="rtl">
            {/* Modal Header */}
            <div className="p-6 bg-slate-900 text-white flex items-center justify-between">
              <div>
                <h3 className="text-xl font-bold">{detailData?.item_name || 'جاري التحميل...'}</h3>
                <p className="text-xs text-slate-400 mt-1 font-mono">{selectedProductCode}</p>
              </div>
              <button 
                onClick={() => setSelectedProductCode(null)} 
                className="w-10 h-10 rounded-full bg-slate-800 hover:bg-slate-700 flex items-center justify-center text-slate-300 transition"
              >
                <X className="w-5 h-5" />
              </button>
            </div>

            {/* Modal Body */}
            {isLoadingDetail ? (
              <div className="p-16 text-center">
                <Loader2 className="w-8 h-8 animate-spin mx-auto text-blue-600" />
                <p className="mt-4 text-gray-500">جاري تحميل إحصائيات المخزون والتحليلات العميقة...</p>
              </div>
            ) : (
              detailData && (
                <div className="p-6 space-y-6">
                  {/* XGBoost Backorder Meter */}
                  <div className={`p-5 rounded-2xl border ${
                    detailData.backorder_risk_flag === 1 
                      ? 'bg-red-50/50 border-red-100' 
                      : 'bg-green-50/50 border-green-100'
                  }`}>
                    <div className="flex items-center justify-between mb-3">
                      <h4 className="font-bold text-gray-900">تقييم مخاطر العجز</h4>
                      <span className={`px-3 py-1 rounded-full text-xs font-bold ${
                        detailData.backorder_risk_flag === 1 ? 'bg-red-100 text-red-700' : 'bg-green-100 text-green-700'
                      }`}>
                        {detailData.backorder_risk_flag === 1 ? 'مرتفع المخاطر' : 'مستقر وآمن'}
                      </span>
                    </div>
                    
                    <div className="flex items-center gap-4">
                      <div className="flex-1 h-3 bg-gray-200 rounded-full overflow-hidden">
                        <div 
                          className={`h-full ${detailData.backorder_risk_flag === 1 ? 'bg-red-600' : 'bg-green-600'}`}
                          style={{ width: `${detailData.backorder_risk_proba * 100}%` }}
                        />
                      </div>
                      <span className={`text-xl font-bold font-mono ${
                        detailData.backorder_risk_flag === 1 ? 'text-red-600' : 'text-green-600'
                      }`}>
                        {(detailData.backorder_risk_proba * 100).toFixed(1)}%
                      </span>
                    </div>
                    <p className="text-xs text-gray-500 mt-2">
                      {detailData.backorder_risk_flag === 1 
                        ? 'تنبيه: يتوقع النموذج احتمالية عجز عالية. نوصي بتأكيد الشراء أو التحول لمورد ذو مدة تسليم أقصر.' 
                        : 'المخزون الحالي كافٍ لمجابهة معدلات الاستهلاك والطلب المتوقع.'}
                    </p>
                  </div>

                  {/* Grid Stats */}
                  <div className="grid grid-cols-2 gap-4">
                    <div className="bg-slate-50 p-4 rounded-xl">
                      <div className="text-xs text-gray-500 mb-1">سرعة دوران الصنف</div>
                      <div className="text-base font-bold text-slate-800">
                        {detailData.movement_category === 'Fast-Moving' ? 'سريع الحركة (Fast)' : 
                         detailData.movement_category === 'Medium-Moving' ? 'متوسط الحركة (Medium)' : 
                         detailData.movement_category === 'Slow-Moving' ? 'بطيء الحركة (Slow)' : 'راكد (Non-Moving)'}
                      </div>
                    </div>
                    
                    <div className="bg-slate-50 p-4 rounded-xl">
                      <div className="text-xs text-gray-500 mb-1">نمط سلوك الطلب</div>
                      <div className="text-base font-bold text-slate-800">
                        {detailData.seasonality_label === 'Seasonal' ? 'موسمي' : 
                         detailData.seasonality_label === 'Regular' ? 'منتظم ومستقر' : 'غير كافٍ للتقييم'}
                      </div>
                    </div>

                    <div className="bg-slate-50 p-4 rounded-xl">
                      <div className="text-xs text-gray-500 mb-1">متوسط المسحوب الأسبوعي</div>
                      <div className="text-base font-bold text-slate-800 font-mono">
                        {detailData.avg_weekly_qty.toFixed(2)} وحدة
                      </div>
                    </div>

                    <div className="bg-slate-50 p-4 rounded-xl">
                      <div className="text-xs text-gray-500 mb-1">نشاط البيع (أسبوع بيع/إجمالي)</div>
                      <div className="text-base font-bold text-slate-800 font-mono">
                        {(detailData.activity_rate * 100).toFixed(0)}% ({detailData.active_weeks} / {detailData.total_weeks})
                      </div>
                    </div>
                  </div>

                  {/* Historical Details */}
                  <div className="space-y-2.5">
                    <h5 className="font-semibold text-gray-800 text-sm border-b border-gray-100 pb-2">تفاصيل الفترات الزمنية</h5>
                    <div className="flex justify-between text-sm py-1.5 border-b border-dashed border-gray-100">
                      <span className="text-gray-500">تاريخ أول بيع مسجل</span>
                      <span className="font-semibold text-gray-800 font-mono">{detailData.first_sale_week}</span>
                    </div>
                    <div className="flex justify-between text-sm py-1.5 border-b border-dashed border-gray-100">
                      <span className="text-gray-500">تاريخ آخر بيع مسجل</span>
                      <span className="font-semibold text-gray-800 font-mono">{detailData.last_sale_week}</span>
                    </div>
                    <div className="flex justify-between text-sm py-1.5 border-b border-dashed border-gray-100">
                      <span className="text-gray-500">أعلى كمية بيعت في أسبوع واحد</span>
                      <span className="font-semibold text-gray-800 font-mono">{detailData.max_weekly_qty} وحدة</span>
                    </div>
                    <div className="flex justify-between text-sm py-1.5">
                      <span className="text-gray-500">إجمالي المبيعات التاريخية</span>
                      <span className="font-semibold text-gray-800 font-mono">{detailData.total_qty_sold} وحدة</span>
                    </div>
                  </div>

                  {/* Action row inside modal */}
                  <div className="pt-4 flex items-center justify-end gap-3 border-t border-gray-100">
                    <button 
                      onClick={() => setSelectedProductCode(null)}
                      className="px-6 py-2.5 border border-gray-200 hover:bg-gray-50 rounded-xl text-gray-700 text-sm transition"
                    >
                      إغلاق التفاصيل
                    </button>
                    {detailData.backorder_risk_flag === 1 && (
                      !isUuid(detailData.product_code) ? (
                        <span className="inline-flex items-center gap-1 text-gray-500 bg-gray-50 px-4 py-2.5 rounded-xl text-sm font-medium border border-gray-200">
                          الصنف غير مسجل بالنظام
                        </span>
                      ) : replenishedItems[detailData.product_code] ? (
                        <span className="inline-flex items-center gap-1 text-green-700 bg-green-50 px-4 py-2.5 rounded-xl text-sm font-medium border border-green-200">
                          <Check className="w-4 h-4" />
                          تم إرسال طلب التوريد
                        </span>
                      ) : (
                        <button
                          onClick={() => handleCreateRequest(detailData.product_code, 100)}
                          disabled={createReplenishmentMutation.isPending}
                          className="inline-flex items-center gap-2 px-6 py-2.5 bg-blue-600 hover:bg-blue-700 text-white rounded-xl text-sm font-bold shadow-md transition"
                        >
                          {createReplenishmentMutation.isPending ? (
                            <Loader2 className="w-4 h-4 animate-spin" />
                          ) : (
                            <ShoppingCart className="w-4 h-4" />
                          )}
                          إنشاء طلب توريد للصنف
                        </button>
                      )
                    )}
                  </div>
                </div>
              )
            )}
          </div>
        </div>
      )}
    </div>
  );
}
