import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { 
  Package, 
  PackageOpen,
  Layers,
  Users, 
  Archive,
  Menu,
  X,
  AlertTriangle,
  Sparkles,
  LogOut
} from 'lucide-react';
import { useLogout } from '../auth/useLogout';
import { useAuth } from '../auth/AuthContext';
import { ProductsList } from './components/ProductsList';
import { ProductDetail } from './components/ProductDetail';
import { CategoriesIngredients } from './components/CategoriesIngredientsDynamic';
import { UnitsSuppliers } from './components/UnitsSuppliersDynamic';
import { StockManagementDynamic as StockManagement } from './components/StockManagementDynamic';
import { BatchDetailDynamic as BatchDetail } from './components/BatchDetailDynamic';
import { LowStockAlerts } from './components/LowStockAlerts';
import { DemandForecast } from './components/DemandForecast';
import { ErrorBoundary } from './components/ErrorBoundary';
import { InventoryReceivingPage } from './InventoryReceivingPage';
import { AnomalyDashboard } from './components/AnomalyDashboard';

import MissingItemsPage from './pages/MissingItemsPage';
import InventoryBatchesReadOnlyPage from './pages/InventoryBatchesReadOnlyPage';

type Page = 
  | 'products'
  | 'product-detail'
  | 'categories-ingredients'
  | 'units-suppliers'
  | 'stock-management'
  | 'batch-detail'
  | 'low-stock-alerts'
  | 'receiving'
  | 'demand-forecast'
  | 'missing-items'
  | 'batches'
  | 'anomaly-dashboard';

export default function InventoryDashboard() {
  const [currentPage, setCurrentPage] = useState<Page>('products');
  const [sidebarOpen, setSidebarOpen] = useState(true);
  const [selectedProductId, setSelectedProductId] = useState<string | null>(null);
  const [selectedBatchId, setSelectedBatchId] = useState<string | null>(null);
  const logout = useLogout();

  const masterDataMenu = [
    { id: 'products', label: 'المنتجات', icon: Package },
  ];

  const stockMenu = [
    { id: 'stock-management', label: 'إدارة المخزون', icon: Archive },
    { id: 'receiving', label: 'استلام البضاعة', icon: PackageOpen },
    { id: 'batches', label: 'مراقبة التشغيلات', icon: Layers },
    { id: 'low-stock-alerts', label: 'تنبيهات نقص المخزون', icon: AlertTriangle },
    { id: 'demand-forecast', label: 'التنبؤ الذكي بالطلب', icon: Sparkles },
    { id: 'anomaly-dashboard', label: 'تحليلات المخاطر والنواقص', icon: AlertTriangle },
    { id: 'missing-items', label: 'كراسة النواقص', icon: AlertTriangle },
  ];

  const navigate = useNavigate();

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
      case 'receiving':
        return (
          <ErrorBoundary fallbackMessage="خطأ في تحميل صفحة استلام البضاعة">
            <div className="p-6">
              <InventoryReceivingPage />
            </div>
          </ErrorBoundary>
        );
      case 'demand-forecast':
        return (
          <ErrorBoundary fallbackMessage="خطأ في تحميل صفحة التنبؤ بالطلب">
            <DemandForecast />
          </ErrorBoundary>
        );
      case 'missing-items':
        return (
          <ErrorBoundary fallbackMessage="خطأ في تحميل كراسة النواقص">
            <div className="p-6">
              <MissingItemsPage />
            </div>
          </ErrorBoundary>
        );
      case 'batches':
        return (
          <ErrorBoundary fallbackMessage="خطأ في تحميل مراقبة التشغيلات">
            <div className="p-6">
              <InventoryBatchesReadOnlyPage />
            </div>
          </ErrorBoundary>
        );
      case 'anomaly-dashboard':
        return (
          <ErrorBoundary fallbackMessage="خطأ في تحميل لوحة تحليلات المخاطر">
            <AnomalyDashboard onNavigate={handleNavigate} />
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

  const { username } = useAuth();
  const userName = username || 'المستخدم';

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
                  onClick={() => {
                    if ('path' in item && item.path) {
                      navigate(item.path);
                    } else {
                      setCurrentPage(item.id as Page);
                    }
                  }}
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
          
          <div className="flex items-center gap-6">
            <div className="flex items-center gap-3">
              <div className="text-left">
                <p className="text-sm text-gray-600">مرحباً،</p>
                <p className="font-medium">{userName}</p>
              </div>
              <div className="w-10 h-10 rounded-full bg-blue-600 flex items-center justify-center text-white">
                {userName.charAt(0).toUpperCase()}
              </div>
            </div>

            <button
              onClick={logout}
              className="group flex items-center gap-2 px-4 py-2 rounded-lg border border-transparent hover:border-blue-200 hover:bg-blue-50 text-slate-600 hover:text-blue-700 transition-all duration-200 focus:outline-none focus:ring-2 focus:ring-blue-500 focus:ring-offset-1"
              aria-label="Logout"
            >
              <LogOut className="w-5 h-5 transition-transform group-hover:-translate-x-1" />
              <span className="font-semibold text-sm">تسجيل الخروج</span>
            </button>
          </div>
        </header>

        {/* Page Content */}
        <main className="flex-1 overflow-auto">
          {renderPage()}
        </main>
      </div>
    </div>
  );
}

