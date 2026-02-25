import { RefreshCw, Search, AlertTriangle, CheckCircle } from 'lucide-react';

const placeholderProducts = [
  { id: 1, name: 'بانادول أقراص', sku: 'PAN-500', current: 15, threshold: 50, status: 'below' },
  { id: 2, name: 'أموكسيسيلين كبسولات', sku: 'AMX-250', current: 8, threshold: 30, status: 'below' },
  { id: 3, name: 'أوميبرازول كبسولات', sku: 'OMP-20', current: 120, threshold: 40, status: 'ok' },
  { id: 4, name: 'ميتفورمين أقراص', sku: 'MTF-500', current: 5, threshold: 25, status: 'critical' },
  { id: 5, name: 'سيتريزين أقراص', sku: 'CTZ-10', current: 200, threshold: 60, status: 'ok' },
];

export default function ReorderPage() {
  const belowThreshold = placeholderProducts.filter((p) => p.status !== 'ok');

  return (
    <div className="space-y-6">
      {/* Page Header */}
      <div>
        <h1 className="text-2xl font-bold text-gray-900">إعادة الطلب</h1>
        <p className="text-gray-500 mt-1">مراقبة مستويات المخزون وتنبيهات إعادة الطلب</p>
      </div>

      {/* Summary */}
      <div className="grid grid-cols-1 sm:grid-cols-3 gap-6">
        <div className="bg-white rounded-xl shadow-sm border border-gray-200 p-6">
          <div className="flex items-center gap-3 mb-2">
            <div className="p-2 rounded-lg bg-red-100">
              <AlertTriangle className="w-5 h-5 text-red-600" />
            </div>
            <span className="text-sm text-gray-500">تحت الحد الأدنى</span>
          </div>
          <p className="text-3xl font-bold text-gray-900">{belowThreshold.length}</p>
        </div>
        <div className="bg-white rounded-xl shadow-sm border border-gray-200 p-6">
          <div className="flex items-center gap-3 mb-2">
            <div className="p-2 rounded-lg bg-green-100">
              <CheckCircle className="w-5 h-5 text-green-600" />
            </div>
            <span className="text-sm text-gray-500">مستوى آمن</span>
          </div>
          <p className="text-3xl font-bold text-gray-900">
            {placeholderProducts.filter((p) => p.status === 'ok').length}
          </p>
        </div>
        <div className="bg-white rounded-xl shadow-sm border border-gray-200 p-6">
          <div className="flex items-center gap-3 mb-2">
            <div className="p-2 rounded-lg bg-amber-100">
              <RefreshCw className="w-5 h-5 text-amber-600" />
            </div>
            <span className="text-sm text-gray-500">إجمالي المنتجات</span>
          </div>
          <p className="text-3xl font-bold text-gray-900">{placeholderProducts.length}</p>
        </div>
      </div>

      {/* Search */}
      <div className="bg-white rounded-xl shadow-sm border border-gray-200 p-4">
        <div className="relative max-w-md">
          <Search className="absolute right-3 top-1/2 -translate-y-1/2 text-gray-400 w-5 h-5" />
          <input
            type="text"
            placeholder="بحث عن منتج..."
            className="w-full pr-10 pl-4 py-2 border border-gray-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-amber-500"
          />
        </div>
      </div>

      {/* Product Table */}
      <div className="bg-white rounded-xl shadow-sm border border-gray-200 overflow-hidden">
        <table className="w-full">
          <thead className="bg-gray-50 border-b border-gray-200">
            <tr>
              <th className="text-right px-6 py-3 text-xs font-medium text-gray-500 uppercase tracking-wider">المنتج</th>
              <th className="text-right px-6 py-3 text-xs font-medium text-gray-500 uppercase tracking-wider">SKU</th>
              <th className="text-right px-6 py-3 text-xs font-medium text-gray-500 uppercase tracking-wider">المخزون الحالي</th>
              <th className="text-right px-6 py-3 text-xs font-medium text-gray-500 uppercase tracking-wider">الحد الأدنى</th>
              <th className="text-right px-6 py-3 text-xs font-medium text-gray-500 uppercase tracking-wider">الحالة</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-gray-200">
            {placeholderProducts.map((product) => (
              <tr key={product.id} className="hover:bg-gray-50 transition-colors">
                <td className="px-6 py-4 text-sm font-medium text-gray-900">{product.name}</td>
                <td className="px-6 py-4 text-sm text-gray-500 font-mono">{product.sku}</td>
                <td className="px-6 py-4 text-sm text-gray-900 font-semibold">{product.current}</td>
                <td className="px-6 py-4 text-sm text-gray-500">{product.threshold}</td>
                <td className="px-6 py-4">
                  {product.status === 'ok' ? (
                    <span className="inline-flex items-center gap-1 px-2.5 py-0.5 rounded-full text-xs font-medium bg-green-100 text-green-800">
                      <CheckCircle className="w-3 h-3" /> آمن
                    </span>
                  ) : product.status === 'critical' ? (
                    <span className="inline-flex items-center gap-1 px-2.5 py-0.5 rounded-full text-xs font-medium bg-red-100 text-red-800">
                      <AlertTriangle className="w-3 h-3" /> حرج
                    </span>
                  ) : (
                    <span className="inline-flex items-center gap-1 px-2.5 py-0.5 rounded-full text-xs font-medium bg-yellow-100 text-yellow-800">
                      <AlertTriangle className="w-3 h-3" /> منخفض
                    </span>
                  )}
                </td>
              </tr>
            ))}
          </tbody>
        </table>

        {/* Footer */}
        <div className="flex flex-col items-center justify-center py-8 text-gray-400 border-t border-gray-100">
          <RefreshCw className="w-10 h-10 mb-2" />
          <p className="text-sm">سيتم عرض البيانات الحقيقية عند ربط API</p>
        </div>
      </div>
    </div>
  );
}
