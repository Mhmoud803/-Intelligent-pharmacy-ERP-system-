import { useState, useEffect } from 'react';
import {
  AlertTriangle,
  ChevronLeft,
  Search,
  X,
  Filter,
  Package,
  MapPin,
  TrendingDown,
  ShoppingCart,
  Loader2,
  Check
} from 'lucide-react';
import { useLowStockProducts, useCreateReplenishmentRequest, useCategories, useLocations } from '../lib/query';
import type { LowStockProduct, LowStockFilters } from '../lib/api/types';

export function LowStockAlerts() {
  const [searchText, setSearchText] = useState('');
  const [showFilters, setShowFilters] = useState(false);
  const [selectedCategory, setSelectedCategory] = useState<string>('');
  const [selectedLocation, setSelectedLocation] = useState<string>('');

  // Debounced search
  const useDebounce = <T,>(value: T, delay: number): T => {
    const [debouncedValue, setDebouncedValue] = useState<T>(value);
    useEffect(() => {
      const handler = setTimeout(() => setDebouncedValue(value), delay);
      return () => clearTimeout(handler);
    }, [value, delay]);
    return debouncedValue;
  };

  const debouncedSearch = useDebounce(searchText, 300);

  // Build filters
  const filters: LowStockFilters = {
    search: debouncedSearch || undefined,
    categoryId: selectedCategory ? parseInt(selectedCategory) : undefined,
    locationId: selectedLocation ? parseInt(selectedLocation) : undefined,
  };

  // Fetch low stock products
  const { data: lowStockProducts = [], isLoading, error } = useLowStockProducts(filters);

  // Fetch categories and locations for filters
  const { data: categories = [] } = useCategories();
  const { data: locations = [] } = useLocations();

  // Stats calculation
  const totalLowStock = lowStockProducts.length;
  const criticalCount = lowStockProducts.filter(p => p.currentStock === 0).length;
  const withRequestCount = lowStockProducts.filter(p => p.hasOpenRequest).length;
  const pendingCount = totalLowStock - withRequestCount;

  const stats = [
    {
      label: 'منتجات ناقصة',
      value: totalLowStock.toString(),
      icon: AlertTriangle,
      color: 'red'
    },
    {
      label: 'نفاد كامل',
      value: criticalCount.toString(),
      icon: TrendingDown,
      color: 'red'
    },
    {
      label: 'بانتظار الطلب',
      value: pendingCount.toString(),
      icon: Package,
      color: 'yellow'
    },
    {
      label: 'تم إنشاء طلب',
      value: withRequestCount.toString(),
      icon: Check,
      color: 'green'
    }
  ];

  const resetFilters = () => {
    setSelectedCategory('');
    setSelectedLocation('');
    setSearchText('');
  };

  return (
    <div className="p-6 space-y-6">
      {/* Breadcrumb */}
      <div className="flex items-center gap-2 text-sm text-gray-600">
        <span>الرئيسية</span>
        <ChevronLeft className="w-4 h-4" />
        <span>إدارة المخزون</span>
        <ChevronLeft className="w-4 h-4" />
        <span className="text-gray-900">تنبيهات نقص المخزون</span>
      </div>

      {/* Header */}
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-2xl mb-1">تنبيهات نقص المخزون</h1>
          <p className="text-gray-600">عرض المنتجات التي وصل مخزونها لأقل من الحد الأدنى</p>
        </div>
      </div>

      {/* Stats Cards */}
      <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-6">
        {stats.map((stat, index) => (
          <div
            key={index}
            className="bg-white rounded-2xl p-6 shadow-sm border border-gray-100"
          >
            <div className="flex items-center justify-between mb-4">
              <div
                className={`w-12 h-12 rounded-xl flex items-center justify-center ${
                  stat.color === 'red'
                    ? 'bg-red-100 text-red-600'
                    : stat.color === 'yellow'
                      ? 'bg-yellow-100 text-yellow-600'
                      : 'bg-green-100 text-green-600'
                }`}
              >
                <stat.icon className="w-6 h-6" />
              </div>
            </div>
            <div className="text-3xl mb-1">{stat.value}</div>
            <div className="text-sm text-gray-600">{stat.label}</div>
          </div>
        ))}
      </div>

      {/* Main Content Card */}
      <div className="bg-white rounded-2xl shadow-sm border border-gray-100">
        {/* Search and Filters */}
        <div className="p-6 border-b border-gray-100 space-y-4">
          <div className="flex items-center gap-4">
            <div className="flex-1 relative">
              <Search className="absolute right-4 top-1/2 -translate-y-1/2 w-5 h-5 text-gray-400" />
              <input
                type="text"
                value={searchText}
                onChange={(e) => setSearchText(e.target.value)}
                placeholder="ابحث باسم المنتج أو الكود..."
                className="w-full pr-12 pl-4 py-3 border border-gray-200 rounded-xl focus:outline-none focus:ring-2 focus:ring-blue-500 focus:border-transparent"
              />
              {searchText && (
                <button
                  onClick={() => setSearchText('')}
                  className="absolute left-4 top-1/2 -translate-y-1/2 text-gray-400 hover:text-gray-600"
                >
                  <X className="w-5 h-5" />
                </button>
              )}
            </div>
            <button
              onClick={() => setShowFilters(!showFilters)}
              className={`flex items-center gap-2 px-6 py-3 rounded-xl border transition-colors ${
                showFilters
                  ? 'bg-blue-50 border-blue-200 text-blue-700'
                  : 'border-gray-200 text-gray-700 hover:bg-gray-50'
              }`}
            >
              <Filter className="w-5 h-5" />
              <span>فلاتر</span>
            </button>
          </div>

          {/* Expanded Filters */}
          {showFilters && (
            <div className="grid grid-cols-1 md:grid-cols-3 gap-4 pt-4 border-t border-gray-100">
              <div>
                <label className="block text-sm text-gray-700 mb-2">التصنيف</label>
                <select
                  value={selectedCategory}
                  onChange={(e) => setSelectedCategory(e.target.value)}
                  className="w-full px-4 py-2.5 border border-gray-200 rounded-lg focus:outline-none focus:ring-2 focus:ring-blue-500"
                >
                  <option value="">كل التصنيفات</option>
                  {categories.map((category) => (
                    <option key={category.id} value={category.id}>
                      {category.name}
                    </option>
                  ))}
                </select>
              </div>

              <div>
                <label className="block text-sm text-gray-700 mb-2">الموقع</label>
                <select
                  value={selectedLocation}
                  onChange={(e) => setSelectedLocation(e.target.value)}
                  className="w-full px-4 py-2.5 border border-gray-200 rounded-lg focus:outline-none focus:ring-2 focus:ring-blue-500"
                >
                  <option value="">كل المواقع</option>
                  {locations.map((location) => (
                    <option key={location.id} value={location.id}>
                      {location.locationName}
                    </option>
                  ))}
                </select>
              </div>

              <div className="flex items-end">
                <button
                  onClick={resetFilters}
                  className="px-6 py-2.5 border border-gray-200 rounded-lg text-gray-700 hover:bg-gray-50 transition-colors"
                >
                  إعادة تعيين
                </button>
              </div>
            </div>
          )}
        </div>

        {/* Loading State */}
        {isLoading && (
          <div className="p-12 text-center">
            <div className="inline-block w-8 h-8 border-4 border-blue-600 border-t-transparent rounded-full animate-spin"></div>
            <p className="mt-4 text-gray-600">جاري التحميل...</p>
          </div>
        )}

        {/* Error State */}
        {error && (
          <div className="p-12 text-center">
            <div className="text-red-600 mb-2">حدث خطأ أثناء تحميل البيانات</div>
            <p className="text-gray-600">{(error as Error).message}</p>
          </div>
        )}

        {/* Empty State */}
        {!isLoading && !error && lowStockProducts.length === 0 && (
          <div className="p-12 text-center text-gray-500">
            <Check className="w-16 h-16 mx-auto mb-4 text-green-400" />
            <p className="text-lg font-medium text-green-600 mb-2">لا توجد منتجات ناقصة</p>
            <p className="text-gray-500">جميع المنتجات متوفرة بمستويات كافية</p>
          </div>
        )}

        {/* Products Table */}
        {!isLoading && !error && lowStockProducts.length > 0 && (
          <div className="overflow-x-auto">
            <table className="w-full">
              <thead className="bg-gray-50 border-b border-gray-100">
                <tr>
                  <th className="text-right px-6 py-4 text-sm text-gray-600">المنتج</th>
                  <th className="text-right px-6 py-4 text-sm text-gray-600">الكود</th>
                  <th className="text-right px-6 py-4 text-sm text-gray-600">التصنيف</th>
                  <th className="text-right px-6 py-4 text-sm text-gray-600">الموقع</th>
                  <th className="text-right px-6 py-4 text-sm text-gray-600">المخزون الحالي</th>
                  <th className="text-right px-6 py-4 text-sm text-gray-600">الحد الأدنى</th>
                  <th className="text-right px-6 py-4 text-sm text-gray-600">الكمية المقترحة</th>
                  <th className="text-right px-6 py-4 text-sm text-gray-600">إجراءات</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-gray-100">
                {lowStockProducts.map((product) => (
                  <LowStockProductRow key={`${product.productId}-${product.locationId}`} product={product} />
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  );
}

interface LowStockProductRowProps {
  product: LowStockProduct;
}

function LowStockProductRow({ product }: LowStockProductRowProps) {
  const [requestedQty, setRequestedQty] = useState(product.suggestedReorderQty.toString());
  const [hasRequest, setHasRequest] = useState(product.hasOpenRequest);
  
  const createReplenishmentMutation = useCreateReplenishmentRequest();

  const handleCreateRequest = async () => {
    const qty = parseInt(requestedQty);
    if (isNaN(qty) || qty <= 0) {
      return;
    }

    try {
      await createReplenishmentMutation.mutateAsync({
        productId: product.productId,
        requestedQty: qty,
        locationId: product.locationId || undefined,
        supplierId: product.supplierId || undefined,
      });
      setHasRequest(true);
    } catch (error) {
      // Error is handled by mutation onError
    }
  };

  const stockPercentage = product.threshold > 0 
    ? Math.min((product.currentStock / product.threshold) * 100, 100) 
    : 0;

  const getStockColor = () => {
    if (product.currentStock === 0) return 'bg-red-500';
    if (stockPercentage < 25) return 'bg-red-400';
    if (stockPercentage < 50) return 'bg-yellow-500';
    return 'bg-yellow-400';
  };

  return (
    <tr className="hover:bg-gray-50 transition-colors group">
      <td className="px-6 py-4">
        <div className="flex items-center gap-3">
          <div className={`w-10 h-10 rounded-lg flex items-center justify-center text-white ${
            product.currentStock === 0 ? 'bg-gradient-to-br from-red-500 to-red-600' : 'bg-gradient-to-br from-yellow-500 to-orange-500'
          }`}>
            <Package className="w-5 h-5" />
          </div>
          <div>
            <span className="font-medium text-gray-900 block">{product.productName}</span>
            {product.supplierName && (
              <span className="text-xs text-gray-500">المورد: {product.supplierName}</span>
            )}
          </div>
        </div>
      </td>
      <td className="px-6 py-4">
        <span className="px-3 py-1 bg-gray-100 text-gray-700 rounded-lg text-sm font-mono">
          {product.sku || '-'}
        </span>
      </td>
      <td className="px-6 py-4">
        <span className="text-gray-600">{product.categoryName || '-'}</span>
      </td>
      <td className="px-6 py-4">
        {product.locationName ? (
          <div className="flex items-center gap-2 text-gray-600">
            <MapPin className="w-4 h-4" />
            <span className="text-sm">{product.locationName}</span>
          </div>
        ) : (
          <span className="text-gray-400">-</span>
        )}
      </td>
      <td className="px-6 py-4">
        <div className="space-y-1">
          <div className="flex items-center gap-2">
            <span className={`text-xl font-bold ${
              product.currentStock === 0 ? 'text-red-600' : 'text-yellow-600'
            }`}>
              {product.currentStock.toLocaleString()}
            </span>
          </div>
          <div className="w-24 h-2 bg-gray-200 rounded-full overflow-hidden">
            <div 
              className={`h-full ${getStockColor()} transition-all`}
              style={{ width: `${stockPercentage}%` }}
            />
          </div>
        </div>
      </td>
      <td className="px-6 py-4">
        <span className="text-gray-600 font-medium">
          {product.threshold.toLocaleString()}
        </span>
      </td>
      <td className="px-6 py-4">
        {hasRequest ? (
          <span className="text-gray-500">-</span>
        ) : (
          <input
            type="number"
            value={requestedQty}
            onChange={(e) => setRequestedQty(e.target.value)}
            min="1"
            className="w-24 px-3 py-1.5 border border-gray-200 rounded-lg focus:outline-none focus:ring-2 focus:ring-blue-500 text-center"
          />
        )}
      </td>
      <td className="px-6 py-4">
        {hasRequest ? (
          <span className="inline-flex items-center gap-2 px-4 py-2 bg-green-100 text-green-700 rounded-lg text-sm">
            <Check className="w-4 h-4" />
            تم إنشاء طلب بالفعل
          </span>
        ) : (
          <button
            onClick={handleCreateRequest}
            disabled={createReplenishmentMutation.isPending || parseInt(requestedQty) <= 0}
            className="inline-flex items-center gap-2 px-4 py-2 bg-blue-600 text-white rounded-lg hover:bg-blue-700 transition-colors disabled:opacity-50 disabled:cursor-not-allowed text-sm"
          >
            {createReplenishmentMutation.isPending ? (
              <>
                <Loader2 className="w-4 h-4 animate-spin" />
                جاري الإنشاء...
              </>
            ) : (
              <>
                <ShoppingCart className="w-4 h-4" />
                إنشاء طلب توريد
              </>
            )}
          </button>
        )}
      </td>
    </tr>
  );
}

