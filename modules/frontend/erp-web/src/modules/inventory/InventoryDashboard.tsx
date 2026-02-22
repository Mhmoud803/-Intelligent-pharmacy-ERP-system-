import { useState } from 'react';
import { 
  Package, 
  Layers,
  Users, 
  Archive,
  Menu,
  X,
  AlertTriangle,
  CalendarClock,
  DollarSign
} from 'lucide-react';
import { useDashboardStats } from './lib/query';
import { ProductsList } from './components/ProductsList';
import { ProductDetail } from './components/ProductDetail';
import { CategoriesIngredients } from './components/CategoriesIngredientsDynamic';
import { UnitsSuppliers } from './components/UnitsSuppliersDynamic';
import { StockManagementDynamic as StockManagement } from './components/StockManagementDynamic';
import { BatchDetailDynamic as BatchDetail } from './components/BatchDetailDynamic';
import { LowStockAlerts } from './components/LowStockAlerts';
import { ErrorBoundary } from './components/ErrorBoundary';

type Page = 
  | 'products'
  | 'product-detail'
  | 'categories-ingredients'
  | 'units-suppliers'
  | 'stock-management'
  | 'batch-detail'
  | 'low-stock-alerts';

export default function InventoryDashboard() {
  const [currentPage, setCurrentPage] = useState<Page>('products');
  const [sidebarOpen, setSidebarOpen] = useState(true);
  const [selectedProductId, setSelectedProductId] = useState<string | null>(null);
  const [selectedBatchId, setSelectedBatchId] = useState<string | null>(null);

  const masterDataMenu = [
    { id: 'products', label: 'المنتجات', icon: Package },
    { id: 'categories-ingredients', label: 'التصنيفات والمكونات', icon: Layers },
    { id: 'units-suppliers', label: 'الوحدات والموردين', icon: Users },
  ];

  const stockMenu = [
    { id: 'stock-management', label: 'إدارة المخزون', icon: Archive },
    { id: 'low-stock-alerts', label: 'تنبيهات نقص المخزون', icon: AlertTriangle },
  ];

  const handleNavigate = (page: Page, id?: string) => {
    if (page === 'product-detail' && id) {
      setSelectedProductId(id);
    } else if (page === 'batch-detail' && id) {
      setSelectedBatchId(id);
    }
    setCurrentPage(page);
  };

  const renderPage = () => {
    switch (currentPage) {
      case 'products':
        return (
          <ErrorBoundary fallbackMessage="خطأ في تحميل صفحة المنتجات">
            <ProductsList onNavigate={handleNavigate} />
          </ErrorBoundary>
        );
      case 'product-detail':
        return (
          <ErrorBoundary fallbackMessage="خطأ في تحميل تفاصيل المنتج">
            <ProductDetail 
              productId={selectedProductId!} 
              onNavigate={handleNavigate}
            />
          </ErrorBoundary>
        );
      case 'categories-ingredients':
        return (
          <ErrorBoundary fallbackMessage="خطأ في تحميل التصنيفات والمكونات">
            <CategoriesIngredients />
          </ErrorBoundary>
        );
      case 'units-suppliers':
        return (
          <ErrorBoundary fallbackMessage="خطأ في تحميل الوحدات والموردين">
            <UnitsSuppliers />
          </ErrorBoundary>
        );
      case 'stock-management':
        return (
          <ErrorBoundary fallbackMessage="خطأ في تحميل إدارة المخزون">
            <StockManagement onNavigate={handleNavigate} />
          </ErrorBoundary>
        );
      case 'batch-detail':
        return (
          <ErrorBoundary fallbackMessage="خطأ في تحميل تفاصيل الدفعة">
            <BatchDetail 
              batchId={selectedBatchId!}
              onNavigate={handleNavigate}
            />
          </ErrorBoundary>
        );
      case 'low-stock-alerts':
        return (
          <ErrorBoundary fallbackMessage="خطأ في تحميل تنبيهات نقص المخزون">
            <LowStockAlerts />
          </ErrorBoundary>
        );
      default:
        return (
          <div className="flex items-center justify-center h-full">
            <div className="text-center">
              <h2 className="text-gray-600 mb-2">قريباً</h2>
              <p className="text-gray-400">هذه الصفحة قيد التطوير</p>
            </div>
          </div>
        );
    }
  };

  // Get user info from localStorage
  const userStr = localStorage.getItem('user');
  const user = userStr ? JSON.parse(userStr) : null;
  const userName = user?.fullName || user?.userName || 'User';

  const { data: dashboardStats } = useDashboardStats(90);
  const formatValue = (n: number) => new Intl.NumberFormat('ar-EG', { minimumFractionDigits: 0, maximumFractionDigits: 0 }).format(n);

  return (
    <div className="flex h-screen bg-gray-50" dir="rtl">
      {/* Sidebar */}
      <aside
        className={`bg-[#1e3a5f] text-white transition-all duration-300 ${
          sidebarOpen ? 'w-64' : 'w-0'
        } overflow-hidden flex-shrink-0`}
      >
        <div className="p-6">
          <h1 className="text-xl mb-8">نظام ERP الصيدلية</h1>
          
          {/* Master Data Module */}
          <div className="mb-6">
            <h3 className="text-xs uppercase tracking-wider text-blue-300 mb-3">
              البيانات الرئيسية
            </h3>
            <nav className="space-y-1">
              {masterDataMenu.map((item) => (
                <button
                  key={item.id}
                  onClick={() => setCurrentPage(item.id as Page)}
                  className={`w-full flex items-center gap-3 px-3 py-2.5 rounded-lg transition-colors ${
                    currentPage === item.id
                      ? 'bg-blue-600 text-white'
                      : 'text-blue-100 hover:bg-blue-900/50'
                  }`}
                >
                  <item.icon className="w-5 h-5" />
                  <span className="text-sm">{item.label}</span>
                </button>
              ))}
            </nav>
          </div>

          {/* Stock Module */}
          <div>
            <h3 className="text-xs uppercase tracking-wider text-blue-300 mb-3">
              إدارة المخزون
            </h3>
            <nav className="space-y-1">
              {stockMenu.map((item) => (
                <button
                  key={item.id}
                  onClick={() => setCurrentPage(item.id as Page)}
                  className={`w-full flex items-center gap-3 px-3 py-2.5 rounded-lg transition-colors ${
                    currentPage === item.id
                      ? 'bg-blue-600 text-white'
                      : 'text-blue-100 hover:bg-blue-900/50'
                  }`}
                >
                  <item.icon className="w-5 h-5" />
                  <span className="text-sm">{item.label}</span>
                </button>
              ))}
            </nav>
          </div>
        </div>
      </aside>

      {/* Main Content */}
      <div className="flex-1 flex flex-col overflow-hidden">
        {/* Top Navigation */}
        <header className="bg-white border-b border-gray-200 px-6 py-4 flex items-center justify-between">
          <div className="flex items-center gap-4">
            <button
              onClick={() => setSidebarOpen(!sidebarOpen)}
              className="p-2 hover:bg-gray-100 rounded-lg transition-colors"
            >
              {sidebarOpen ? (
                <X className="w-5 h-5 text-gray-600" />
              ) : (
                <Menu className="w-5 h-5 text-gray-600" />
              )}
            </button>
          </div>
          
          <div className="flex items-center gap-4">
            <div className="text-left">
              <p className="text-sm text-gray-600">مرحباً،</p>
              <p className="font-medium">{userName}</p>
            </div>
            <div className="w-10 h-10 rounded-full bg-blue-600 flex items-center justify-center text-white">
              {userName.charAt(0).toUpperCase()}
            </div>
          </div>
        </header>

        {/* Dashboard stats strip */}
        {dashboardStats && (
          <div className="bg-white border-b border-gray-100 px-6 py-3 flex flex-wrap gap-4">
            <div className="flex items-center gap-2 px-4 py-2 rounded-xl bg-blue-50 text-blue-800">
              <Package className="w-5 h-5" />
              <span className="text-sm font-medium">إجمالي المنتجات</span>
              <span className="font-bold">{formatValue(dashboardStats.totalProducts)}</span>
            </div>
            <div className={`flex items-center gap-2 px-4 py-2 rounded-xl ${dashboardStats.lowStockCount > 0 ? 'bg-red-50 text-red-800' : 'bg-green-50 text-green-800'}`}>
              <AlertTriangle className="w-5 h-5" />
              <span className="text-sm font-medium">نقص مخزون</span>
              <span className="font-bold">{formatValue(dashboardStats.lowStockCount)}</span>
            </div>
            <div className={`flex items-center gap-2 px-4 py-2 rounded-xl ${dashboardStats.nearExpiryCount > 0 ? 'bg-amber-50 text-amber-800' : 'bg-green-50 text-green-800'}`}>
              <CalendarClock className="w-5 h-5" />
              <span className="text-sm font-medium">قرب الانتهاء</span>
              <span className="font-bold">{formatValue(dashboardStats.nearExpiryCount)}</span>
            </div>
            <div className="flex items-center gap-2 px-4 py-2 rounded-xl bg-green-50 text-green-800">
              <DollarSign className="w-5 h-5" />
              <span className="text-sm font-medium">قيمة المخزون</span>
              <span className="font-bold">{formatValue(dashboardStats.totalInventoryValue)}</span>
            </div>
          </div>
        )}

        {/* Page Content */}
        <main className="flex-1 overflow-auto">
          {renderPage()}
        </main>
      </div>
    </div>
  );
}

