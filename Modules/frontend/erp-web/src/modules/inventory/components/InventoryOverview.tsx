import {
  Package,
  AlertTriangle,
  CalendarClock,
  Archive,
  ChevronLeft,
  ArrowLeft
} from 'lucide-react';
import { useProducts, useBatches, useLowStockProducts, useLocations } from '../lib/query';

interface InventoryOverviewProps {
  onNavigate: (page: 'products' | 'stock-management' | 'low-stock-alerts' | 'product-detail' | 'batch-detail', id?: string) => void;
}

export function InventoryOverview({ onNavigate }: InventoryOverviewProps) {
  const { data: productsData } = useProducts({ page: 0, pageSize: 1 });
  const { data: batchesData } = useBatches({ page: 0, pageSize: 100 });
  const { data: lowStockProducts = [] } = useLowStockProducts({});
  const { data: locations = [] } = useLocations();

  const totalProducts = productsData?.totalElements ?? 0;

  const today = new Date();
  const nearExpiryCount = (batchesData?.content ?? batchesData?.data ?? []).filter((b: { expiryDate: string }) => {
    const expiry = new Date(b.expiryDate);
    const days = Math.ceil((expiry.getTime() - today.getTime()) / (1000 * 60 * 60 * 24));
    return days >= 0 && days <= 90;
  }).length;

  const lowStockCount = lowStockProducts.length;

  const stats = [
    {
      label: 'إجمالي المنتجات',
      value: totalProducts.toLocaleString(),
      icon: Package,
      color: 'blue',
      onClick: () => onNavigate('products'),
    },
    {
      label: 'منتجات ناقصة',
      value: lowStockCount.toLocaleString(),
      icon: AlertTriangle,
      color: lowStockCount > 0 ? 'red' : 'green',
      onClick: () => onNavigate('low-stock-alerts'),
    },
    {
      label: 'قريبة الانتهاء',
      value: nearExpiryCount.toLocaleString(),
      icon: CalendarClock,
      color: nearExpiryCount > 0 ? 'yellow' : 'green',
      onClick: () => onNavigate('stock-management'),
    },
    {
      label: 'المواقع',
      value: locations.length.toLocaleString(),
      icon: Archive,
      color: 'gray',
    },
  ];

  const getColorClasses = (color: string) => {
    switch (color) {
      case 'red':
        return 'bg-red-100 text-red-600';
      case 'yellow':
        return 'bg-yellow-100 text-yellow-600';
      case 'green':
        return 'bg-green-100 text-green-600';
      case 'blue':
        return 'bg-blue-100 text-blue-600';
      default:
        return 'bg-gray-100 text-gray-600';
    }
  };

  return (
    <div className="p-6 space-y-6">
      {/* Breadcrumb */}
      <div className="flex items-center gap-2 text-sm text-gray-600">
        <span className="text-gray-900 font-medium">لوحة التحكم</span>
      </div>

      {/* Header */}
      <div>
        <h1 className="text-2xl mb-1">نظرة عامة على المخزون</h1>
        <p className="text-gray-600">ملخص المخزون والإحصائيات الرئيسية</p>
      </div>

      {/* Stats Cards - Checklist §15: Dashboard with total products, low stock, near expiry, color indicators */}
      <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-6">
        {stats.map((stat, index) => (
          <div
            key={index}
            onClick={stat.onClick}
            className={`bg-white rounded-2xl p-6 shadow-sm border border-gray-100 hover:shadow-md transition-shadow ${
              stat.onClick ? 'cursor-pointer' : ''
            }`}
          >
            <div className="flex items-center justify-between mb-4">
              <div
                className={`w-12 h-12 rounded-xl flex items-center justify-center ${getColorClasses(stat.color)}`}
              >
                <stat.icon className="w-6 h-6" />
              </div>
              {stat.onClick && (
                <ChevronLeft className="w-5 h-5 text-gray-400" />
              )}
            </div>
            <div className="text-3xl mb-1 font-bold">{stat.value}</div>
            <div className="text-sm text-gray-600">{stat.label}</div>
          </div>
        ))}
      </div>

      {/* Quick Actions */}
      <div className="bg-white rounded-2xl shadow-sm border border-gray-100 p-6">
        <h3 className="text-lg mb-4">إجراءات سريعة</h3>
        <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
          <button
            onClick={() => onNavigate('products')}
            className="flex items-center gap-4 p-4 border border-gray-200 rounded-xl hover:bg-gray-50 hover:border-blue-200 transition-colors text-right"
          >
            <div className="w-10 h-10 rounded-lg bg-blue-100 flex items-center justify-center">
              <Package className="w-5 h-5 text-blue-600" />
            </div>
            <div className="flex-1">
              <div className="font-medium text-gray-900">المنتجات</div>
              <div className="text-sm text-gray-600">عرض وإدارة المنتجات</div>
            </div>
            <ArrowLeft className="w-5 h-5 text-gray-400" />
          </button>

          <button
            onClick={() => onNavigate('stock-management')}
            className="flex items-center gap-4 p-4 border border-gray-200 rounded-xl hover:bg-gray-50 hover:border-blue-200 transition-colors text-right"
          >
            <div className="w-10 h-10 rounded-lg bg-green-100 flex items-center justify-center">
              <Archive className="w-5 h-5 text-green-600" />
            </div>
            <div className="flex-1">
              <div className="font-medium text-gray-900">إدارة المخزون</div>
              <div className="text-sm text-gray-600">الدفعات ومستويات المخزون</div>
            </div>
            <ArrowLeft className="w-5 h-5 text-gray-400" />
          </button>

          <button
            onClick={() => onNavigate('low-stock-alerts')}
            className="flex items-center gap-4 p-4 border border-gray-200 rounded-xl hover:bg-gray-50 hover:border-blue-200 transition-colors text-right"
          >
            <div className="w-10 h-10 rounded-lg bg-red-100 flex items-center justify-center">
              <AlertTriangle className="w-5 h-5 text-red-600" />
            </div>
            <div className="flex-1">
              <div className="font-medium text-gray-900">تنبيهات نقص المخزون</div>
              <div className="text-sm text-gray-600">
                {lowStockCount} منتج يحتاج إعادة ترتيب
              </div>
            </div>
            <ArrowLeft className="w-5 h-5 text-gray-400" />
          </button>
        </div>
      </div>

      {/* Status Summary - Color indicators per checklist */}
      <div className="bg-white rounded-2xl shadow-sm border border-gray-100 p-6">
        <h3 className="text-lg mb-4">مؤشرات الحالة</h3>
        <div className="flex flex-wrap gap-4">
          <div className="flex items-center gap-2">
            <div className="w-4 h-4 rounded-full bg-green-500" />
            <span className="text-sm text-gray-700">طبيعي</span>
          </div>
          <div className="flex items-center gap-2">
            <div className="w-4 h-4 rounded-full bg-yellow-500" />
            <span className="text-sm text-gray-700">يحتاج انتباه (قريب الانتهاء / مخزون منخفض)</span>
          </div>
          <div className="flex items-center gap-2">
            <div className="w-4 h-4 rounded-full bg-red-500" />
            <span className="text-sm text-gray-700">حرج (نفاد كامل / منتهي الصلاحية)</span>
          </div>
        </div>
      </div>
    </div>
  );
}
