import React, { useEffect } from 'react';
import { useAuth } from '../AuthContext';
import { useNavigate } from 'react-router-dom';
import { PackageSearch, Warehouse, ShoppingCart, LogOut, LayoutDashboard, Store, Landmark, Users } from 'lucide-react';

interface ModuleCardProps {
  title: string;
  description: string;
  icon: React.ReactNode;
  onClick: () => void;
  colorClass: string;
}

const ModuleCard = ({ title, description, icon, onClick, colorClass }: ModuleCardProps) => (
  <div
    role="button"
    tabIndex={0}
    onClick={onClick}
    onKeyDown={(e) => {
      if (e.key === 'Enter' || e.key === ' ') {
        e.preventDefault();
        onClick();
      }
    }}
    className="group relative cursor-pointer overflow-hidden rounded-2xl border border-slate-100 bg-white p-8 shadow-sm transition-all duration-300 hover:-translate-y-1 hover:shadow-xl focus:outline-none focus:ring-2 focus:ring-blue-500 focus:ring-offset-2"
  >
    <div
      className={`absolute top-0 start-0 -ms-8 -mt-8 h-32 w-32 rounded-ee-full bg-gradient-to-br ${colorClass} opacity-10 transition-transform group-hover:scale-110`}
    />
    <div className={`mb-6 inline-flex rounded-xl bg-gradient-to-br p-3 ${colorClass} text-white shadow-md`}>
      {icon}
    </div>
    <h3 className="mb-2 text-xl font-bold text-slate-900">{title}</h3>
    <p className="text-sm leading-relaxed text-slate-500">{description}</p>
  </div>
);

export default function PortalPage() {
  const { roles, logout, username } = useAuth();
  const navigate = useNavigate();

  useEffect(() => {
    document.title = 'مركز الوحدات - نظام ERP الصيدلية';
    document.documentElement.lang = 'ar';
    document.documentElement.dir = 'rtl';
    return () => {
      document.documentElement.lang = 'en';
      document.documentElement.dir = 'ltr';
    };
  }, []);

  const allModules = [
    {
      title: 'المستودعات',
      path: '/warehouse',
      icon: <Warehouse className="h-6 w-6" />,
      requiredRole: 'ROLE_WAREHOUSE_CLERK',
      colorClass: 'from-orange-400 to-red-500',
      description: 'إدارة تتبع المواقع المتعددة، التحويلات بين المواقع، حركات المخزون، وتجهيز الطلبات.',
    },
    {
      title: 'المخزون',
      path: '/inventory',
      icon: <PackageSearch className="h-6 w-6" />,
      requiredRole: 'ROLE_INVENTORY_MANAGER',
      colorClass: 'from-blue-400 to-indigo-600',
      description: 'الإشراف على الكتالوج الرئيسي، مستويات المخزون في جميع المواقع، انتهاء الدفعات، وتصنيف المنتجات.',
    },
    {
      title: 'المشتريات',
      path: '/purchases',
      icon: <ShoppingCart className="h-6 w-6" />,
      requiredRole: 'ROLE_PURCHASES_OFFICER',
      colorClass: 'from-emerald-400 to-teal-600',
      description: 'إدارة علاقات الموردين، طلبات عروض الأسعار، إنشاء أوامر الشراء، واستخراج الفواتير بالذكاء الاصطناعي.',
    },
    {
      title: 'نقاط البيع (POS)',
      path: '/pos',
      icon: <Store className="h-6 w-6" />,
      requiredRole: 'ROLE_PHARMACIST',
      colorClass: 'from-purple-400 to-purple-600',
      description: 'إدارة واجهة المبيعات السريعة للصيدلية، إتمام عمليات الدفع، ومزامنة الفواتير فوراً.',
    },
    {
      title: 'المالية والحسابات',
      path: '/financial',
      icon: <Landmark className="h-6 w-6" />,
      requiredRole: 'ROLE_FINANCIAL_MANAGER',
      colorClass: 'from-amber-400 to-amber-600',
      description: 'إدارة المدفوعات، فواتير الموردين، والقيود المحاسبية بالتكامل الآلي مع نظام Odoo.',
    },
    {
      title: 'الموارد البشرية',
      path: '/admin/assign-employee',
      icon: <Users className="h-6 w-6" />,
      requiredRole: 'ROLE_ADMIN',   // will also be shown to GENERAL_MANAGER via admin-override logic
      colorClass: 'from-rose-400 to-pink-600',
      description: 'تسجيل الموظفين الجدد، تحديد أدوارهم الوظيفية، وربطهم بمواقع العمل.',
    },
  ];

  const safeUserRoles = roles || [];

  const isAdmin =
    safeUserRoles.includes('ROLE_ADMIN') ||
    safeUserRoles.includes('ADMIN') ||
    safeUserRoles.includes('ROLE_GENERAL_MANAGER') ||
    safeUserRoles.includes('GENERAL_MANAGER');

  // Filter the array dynamically:
  // Admins/GMs see everything. Others see only modules matching their role.
  const visibleModules = allModules.filter((module) => {
    // HR/Admin module is exclusive to ADMIN & GENERAL_MANAGER
    if (module.path === '/admin/assign-employee') return isAdmin;
    // All other modules: admins see all, others see their own role
    return (
      isAdmin ||
      safeUserRoles.includes(module.requiredRole) ||
      safeUserRoles.includes(module.requiredRole.replace('ROLE_', ''))
    );
  });

  return (
    <div className="min-h-screen bg-slate-50 font-sans text-slate-900" dir="rtl" lang="ar">
      <header className="sticky top-0 z-10 border-b border-slate-200 bg-white shadow-sm">
        <div className="mx-auto flex max-w-7xl items-center justify-between px-4 py-4 sm:px-6 lg:px-8">
          <div className="flex items-center gap-3">
            <LayoutDashboard className="h-6 w-6 text-blue-600" aria-hidden="true" />
            <h1 className="text-xl font-bold text-slate-900">بوابة الوحدات</h1>
          </div>
          <div className="flex items-center gap-4">
            <div className="text-sm">
              <span className="text-slate-500">مرحباً، </span>
              <span className="font-semibold text-slate-900" dir="ltr">
                {username}
              </span>
            </div>
            <button
              type="button"
              onClick={logout}
              className="inline-flex items-center gap-2 rounded-lg border border-slate-300 bg-white px-4 py-2 text-sm font-medium text-slate-700 transition-colors hover:bg-slate-50 hover:text-red-600 focus:outline-none focus:ring-2 focus:ring-red-500"
            >
              <LogOut className="h-4 w-4" aria-hidden="true" />
              تسجيل الخروج
            </button>
          </div>
        </div>
      </header>

      <main className="mx-auto max-w-7xl px-4 py-12 sm:px-6 lg:px-8">
        <div className="mb-10">
          <h2 className="text-3xl font-extrabold tracking-tight text-slate-900 sm:text-4xl">
            مركز النظام
          </h2>
          <p className="mt-4 max-w-2xl text-lg leading-relaxed text-slate-500">
            اختر وحدة أدناه للوصول إلى عملياتك. يتم تقييد العرض بشكل آمن وفقاً للأدوار
            المسندة إليك.
          </p>
        </div>

        {visibleModules.length === 0 ? (
          <div className="flex flex-col items-center justify-center py-16 px-4 text-center bg-white rounded-2xl border border-slate-200 shadow-sm">
            <LayoutDashboard className="h-16 w-16 text-slate-300 mb-4" />
            <h3 className="text-xl font-bold text-slate-800 mb-2">لا توجد وحدات متاحة</h3>
            <p className="text-slate-500 max-w-md leading-relaxed">
              عفواً، لا تملك أي صلاحيات لعرض هذه الصفحة، أو أن الصلاحيات لم يتم تحميلها بشكل صحيح.
            </p>
          </div>
        ) : (
          <div className="grid grid-cols-1 gap-6 sm:grid-cols-2 lg:grid-cols-3 xl:gap-8">
            {visibleModules.map((module) => (
              <ModuleCard
                key={module.path}
                title={module.title}
                description={module.description}
                icon={module.icon}
                colorClass={module.colorClass}
                onClick={() => navigate(module.path)}
              />
            ))}
          </div>
        )}
      </main>
    </div>
  );
}
