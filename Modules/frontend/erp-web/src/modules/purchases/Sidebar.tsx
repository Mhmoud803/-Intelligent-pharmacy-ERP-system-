import { 
  LayoutDashboard, 
  ShoppingCart, 
  Package, 
  FileText, 
  TrendingUp, 
  BarChart3,
  ArrowLeftRight,
  ClipboardList,
  PackageCheck,
  RotateCcw,
  Users,
  Brain,
  Settings,
  Warehouse,
  RefreshCcw,
  FileBarChart
} from 'lucide-react';

interface SidebarProps {
  activePage: string;
  setActivePage: (page: string) => void;
}

export function Sidebar({ activePage, setActivePage }: SidebarProps) {
  const menuItems = [
    { id: 'dashboard', label: 'لوحة التحكم', icon: LayoutDashboard },
    { id: 'warehouse-requests', label: 'طلبات المخزن', icon: Warehouse },
    { id: 'quotations', label: 'عروض الأسعار', icon: FileText },
    { id: 'purchase-orders', label: 'أوامر الشراء', icon: ShoppingCart },
    { id: 'goods-receipt', label: 'استلام البضائع', icon: PackageCheck },
    { id: 'returns', label: 'إدارة المرتجعات', icon: RefreshCcw },
    { id: 'suppliers', label: 'تحليل الموردين', icon: Users },
    { id: 'reports', label: 'التقارير', icon: FileBarChart },
    { id: 'ai-forecasting', label: 'التنبؤ بالذكاء', icon: TrendingUp },
  ];

  return (
    <div className="w-64 bg-[#1e293b] text-white flex flex-col shadow-xl">
      <div className="p-6 border-b border-gray-700">
        <div className="flex items-center gap-3">
          <Package className="w-8 h-8 text-blue-400" />
          <div>
            <div className="font-bold">نظام الصيدلية</div>
            <div className="text-sm text-gray-400">إدارة المشتريات</div>
          </div>
        </div>
      </div>

      <nav className="flex-1 overflow-y-auto py-4">
        {menuItems.map((item) => {
          const Icon = item.icon;
          const isActive = activePage === item.id;
          
          return (
            <button
              key={item.id}
              onClick={() => setActivePage(item.id)}
              className={`w-full flex items-center gap-3 px-6 py-3 transition-colors ${
                isActive 
                  ? 'bg-blue-600 text-white border-r-4 border-blue-400' 
                  : 'text-gray-300 hover:bg-gray-700 hover:text-white'
              }`}
            >
              <Icon className="w-5 h-5" />
              <span>{item.label}</span>
            </button>
          );
        })}
      </nav>

      <div className="p-6 border-t border-gray-700">
        <button className="w-full flex items-center gap-3 px-4 py-3 text-gray-300 hover:bg-gray-700 hover:text-white transition-colors rounded-lg">
          <Settings className="w-5 h-5" />
          <span>الإعدادات</span>
        </button>
      </div>
    </div>
  );
}