import { useState } from 'react';
import { Outlet, useNavigate, useLocation } from 'react-router-dom';
import {
  LayoutDashboard,
  ClipboardCheck,
  Warehouse,
  Menu,
  X,
  Home,
  Building2,
  ListChecks,
  Truck,
  LogOut,
  Undo2,
  PackagePlus,
  ShoppingCart,
  Boxes,
} from 'lucide-react';
import { useLogout } from '../auth/useLogout';
import { useAuth } from '../auth/AuthContext';

const MAIN_WAREHOUSE_ID = '11111111-1111-1111-1111-111111111111';

const allMenuItems = [
  { id: 'dashboard', path: '/warehouse', label: 'لوحة التحكم', icon: LayoutDashboard, roles: [] as string[] },
  { id: 'stock', path: '/warehouse/stock', label: 'مخزون المستودع', icon: Boxes, roles: [] as string[] },
  { id: 'supplier-receipts', path: '/warehouse/supplier-receipts', label: 'استلام بضائع الموردين', icon: ShoppingCart, roles: [] as string[] },
  { id: 'incoming-transfers', path: '/warehouse/receipts', label: 'استلام التحويلات', icon: ClipboardCheck, roles: [] as string[] },
  { id: 'dispatches', path: '/warehouse/dispatches', label: 'مراقبة الصادرات', icon: Truck, roles: [] as string[] },
  { id: 'nodes', path: '/warehouse/nodes', label: 'إدارة الفروع', icon: Building2, roles: [] as string[] },
  { id: 'requests', path: '/warehouse/requests', label: 'طلبات التعبئة', icon: ListChecks, roles: [] as string[] },
  { id: 'returns', path: '/warehouse/returns', label: 'المرتجعات', icon: Undo2, roles: [] as string[] },
  { id: 'products', path: '/warehouse/products', label: 'إدارة المنتجات', icon: PackagePlus, roles: [] as string[] },
  { id: 'manage-warehouses', path: '/warehouse/manage', label: 'إدارة المستودعات', icon: Warehouse, roles: ['ADMIN', 'GENERAL_MANAGER', 'ROLE_ADMIN'] },
];

export default function WarehouseLayout() {
  const [sidebarOpen, setSidebarOpen] = useState(true);
  const navigate = useNavigate();
  const location = useLocation();
  const logout = useLogout();
  const { username, locationId, hasAnyRole } = useAuth();

  const isMainWarehouse = locationId === MAIN_WAREHOUSE_ID;
  const isSuperAdmin = hasAnyRole(['ADMIN', 'GENERAL_MANAGER', 'ROLE_ADMIN']);

  // Filter menu: show إدارة المستودعات only for main warehouse user or super admin
  const menuItems = allMenuItems.filter((item) => {
    if (item.id === 'manage-warehouses') return isMainWarehouse || isSuperAdmin;
    if (item.id === 'supplier-receipts') return isMainWarehouse;
    if (item.id === 'incoming-transfers') return !isMainWarehouse;
    return true;
  });

  const isActive = (path: string) => {
    if (path === '/warehouse') {
      return location.pathname === '/warehouse' || location.pathname === '/warehouse/';
    }
    return location.pathname.startsWith(path);
  };

  return (
    <div className="flex h-screen bg-gray-50" dir="rtl">
      {/* Sidebar */}
      <aside
        className={`bg-[#1e293b] text-white transition-all duration-300 flex flex-col ${
          sidebarOpen ? 'w-64' : 'w-0'
        } overflow-hidden flex-shrink-0`}
      >
        <div className="p-6 border-b border-gray-700">
          <div className="flex items-center gap-3">
            <Warehouse className="w-8 h-8 text-amber-400" />
            <div>
              <div className="font-bold">نظام الصيدلية</div>
              <div className="text-sm text-gray-400">إدارة المستودعات</div>
            </div>
          </div>
        </div>

        <nav className="flex-1 overflow-y-auto py-4">
          {menuItems.map((item) => {
            const Icon = item.icon;
            const active = isActive(item.path);

            return (
              <button
                key={item.id}
                onClick={() => navigate(item.path)}
                className={`w-full flex items-center gap-3 px-6 py-3 transition-colors ${
                  active
                    ? 'bg-amber-600 text-white border-r-4 border-amber-400'
                    : 'text-gray-300 hover:bg-gray-700 hover:text-white'
                }`}
              >
                <Icon className="w-5 h-5" />
                <span>{item.label}</span>
              </button>
            );
          })}
        </nav>

        <div className="p-4 border-t border-gray-700 space-y-1">
          <button
            onClick={() => navigate('/')}
            className="w-full flex items-center gap-3 px-4 py-3 text-gray-300 hover:bg-gray-700 hover:text-white transition-colors rounded-lg"
          >
            <Home className="w-5 h-5" />
            <span>الصفحة الرئيسية</span>
          </button>
        </div>
      </aside>

      {/* Main Content */}
      <div className="flex-1 flex flex-col overflow-hidden">
        {/* Top Navigation */}
        <header className="bg-white border-b border-gray-200 px-6 py-4 flex items-center justify-between shadow-sm">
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
            <h2 className="text-lg font-semibold text-gray-800">
              {menuItems.find((item) => isActive(item.path))?.label || 'المستودعات'}
            </h2>
          </div>

          <div className="flex items-center gap-6">
            <div className="flex items-center gap-3">
              <div className="text-left">
                <p className="text-sm text-gray-600">مرحباً،</p>
                <p className="font-medium">{username || 'المستخدم'}</p>
              </div>
              <div className="w-10 h-10 rounded-full bg-amber-600 flex items-center justify-center text-white font-bold">
                {username ? username[0].toUpperCase() : 'م'}
              </div>
            </div>

            <button
              onClick={logout}
              className="group flex items-center gap-2 px-4 py-2 rounded-lg border border-transparent hover:border-amber-200 hover:bg-amber-50 text-slate-600 hover:text-amber-700 transition-all duration-200 focus:outline-none focus:ring-2 focus:ring-amber-500 focus:ring-offset-1"
              aria-label="Logout"
            >
              <LogOut className="w-5 h-5 transition-transform group-hover:-translate-x-1" />
              <span className="font-semibold text-sm">تسجيل الخروج</span>
            </button>
          </div>
        </header>

        {/* Page Content */}
        <main className="flex-1 overflow-y-auto p-6">
          <Outlet />
        </main>
      </div>
    </div>
  );
}
