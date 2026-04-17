import { useNavigate } from 'react-router-dom';
import { Package, ShoppingCart, Warehouse } from 'lucide-react';

export default function LandingPage() {
  const navigate = useNavigate();

  return (
    <div className="min-h-screen flex items-center justify-center px-4 bg-gradient-to-br from-teal-50 via-white to-blue-50" dir="rtl">
      <div className="w-full max-w-6xl">
        <div className="text-center mb-12">
          <h1 className="text-4xl font-bold text-gray-900 mb-4">
            نظام ERP الصيدلية
          </h1>
          <p className="text-lg text-gray-600">
            اختر الوحدة للبدء
          </p>
        </div>

        <div className="grid md:grid-cols-3 gap-8">
          {/* Purchases Box */}
          <div
            onClick={() => navigate('/purchases/dashboard')}
            className="group relative bg-white rounded-2xl shadow-lg hover:shadow-2xl transition-all duration-300 cursor-pointer overflow-hidden border-2 border-transparent hover:border-blue-500"
          >
            <div className="absolute inset-0 bg-gradient-to-br from-blue-500/10 to-teal-500/10 opacity-0 group-hover:opacity-100 transition-opacity duration-300" />
            <div className="relative p-8">
              <div className="flex items-center justify-center w-20 h-20 bg-gradient-to-br from-blue-500 to-blue-600 rounded-xl mb-6 group-hover:scale-110 transition-transform duration-300">
                <ShoppingCart className="w-10 h-10 text-white" />
              </div>
              <h2 className="text-2xl font-bold text-gray-900 mb-3">
                المشتريات
              </h2>
              <p className="text-gray-600 mb-6">
                إدارة أوامر الشراء والموردين وعروض الأسعار وطلبات المخزن
              </p>
              <div className="flex items-center text-blue-600 font-semibold group-hover:-translate-x-2 transition-transform duration-300">
                <span>الذهاب إلى المشتريات</span>
                <svg
                  className="w-5 h-5 me-2"
                  fill="none"
                  stroke="currentColor"
                  viewBox="0 0 24 24"
                >
                  <path
                    strokeLinecap="round"
                    strokeLinejoin="round"
                    strokeWidth={2}
                    d="M15 19l-7-7 7-7"
                  />
                </svg>
              </div>
            </div>
          </div>

          {/* Inventory Box */}
          <div
            onClick={() => navigate('/inventory/dashboard')}
            className="group relative bg-white rounded-2xl shadow-lg hover:shadow-2xl transition-all duration-300 cursor-pointer overflow-hidden border-2 border-transparent hover:border-teal-500"
          >
            <div className="absolute inset-0 bg-gradient-to-br from-teal-500/10 to-green-500/10 opacity-0 group-hover:opacity-100 transition-opacity duration-300" />
            <div className="relative p-8">
              <div className="flex items-center justify-center w-20 h-20 bg-gradient-to-br from-teal-500 to-teal-600 rounded-xl mb-6 group-hover:scale-110 transition-transform duration-300">
                <Package className="w-10 h-10 text-white" />
              </div>
              <h2 className="text-2xl font-bold text-gray-900 mb-3">
                المخزون
              </h2>
              <p className="text-gray-600 mb-6">
                إدارة المنتجات والدفعات والمواقع ومستويات المخزون
              </p>
              <div className="flex items-center text-teal-600 font-semibold group-hover:-translate-x-2 transition-transform duration-300">
                <span>الذهاب إلى المخزون</span>
                <svg
                  className="w-5 h-5 me-2"
                  fill="none"
                  stroke="currentColor"
                  viewBox="0 0 24 24"
                >
                  <path
                    strokeLinecap="round"
                    strokeLinejoin="round"
                    strokeWidth={2}
                    d="M15 19l-7-7 7-7"
                  />
                </svg>
              </div>
            </div>
          </div>

          {/* Warehouse Box */}
          <div
            onClick={() => navigate('/warehouse')}
            className="group relative bg-white rounded-2xl shadow-lg hover:shadow-2xl transition-all duration-300 cursor-pointer overflow-hidden border-2 border-transparent hover:border-amber-500"
          >
            <div className="absolute inset-0 bg-gradient-to-br from-amber-500/10 to-orange-500/10 opacity-0 group-hover:opacity-100 transition-opacity duration-300" />
            <div className="relative p-8">
              <div className="flex items-center justify-center w-20 h-20 bg-gradient-to-br from-amber-500 to-amber-600 rounded-xl mb-6 group-hover:scale-110 transition-transform duration-300">
                <Warehouse className="w-10 h-10 text-white" />
              </div>
              <h2 className="text-2xl font-bold text-gray-900 mb-3">
                المستودعات
              </h2>
              <p className="text-gray-600 mb-6">
                إدارة الاستلام والتحويلات والفحص وحركات المخزون
              </p>
              <div className="flex items-center text-amber-600 font-semibold group-hover:-translate-x-2 transition-transform duration-300">
                <span>الذهاب إلى المستودعات</span>
                <svg
                  className="w-5 h-5 me-2"
                  fill="none"
                  stroke="currentColor"
                  viewBox="0 0 24 24"
                >
                  <path
                    strokeLinecap="round"
                    strokeLinejoin="round"
                    strokeWidth={2}
                    d="M15 19l-7-7 7-7"
                  />
                </svg>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}

