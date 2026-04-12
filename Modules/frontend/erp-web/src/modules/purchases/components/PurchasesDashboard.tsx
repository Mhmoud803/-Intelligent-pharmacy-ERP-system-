import { 
  TrendingUp, 
  TrendingDown, 
  Package, 
  ShoppingCart, 
  AlertTriangle,
  Clock,
  CheckCircle,
  XCircle,
  ArrowLeft,
  Warehouse,
  FileText,
  DollarSign
} from 'lucide-react';
import { BarChart, Bar, LineChart, Line, PieChart, Pie, Cell, XAxis, YAxis, CartesianGrid, Tooltip, Legend, ResponsiveContainer } from 'recharts';
import { useState, useEffect } from 'react';
import { supplierAPI, rfqAPI, purchaseOrderAPI } from '../services/api';
import { Loader2 } from 'lucide-react';

interface PurchasesDashboardProps {
  setActivePage?: (page: string) => void;
}

export function PurchasesDashboard({ setActivePage }: PurchasesDashboardProps) {
  const [selectedRequest, setSelectedRequest] = useState<any>(null);
  const [loading, setLoading] = useState(true);
  const [suppliersCount, setSuppliersCount] = useState(0);
  const [rfqsCount, setRfqsCount] = useState(0);
  const [activeRFQsCount, setActiveRFQsCount] = useState(0);
  const [purchaseOrdersCount, setPurchaseOrdersCount] = useState(0);

  useEffect(() => {
    fetchDashboardData();
  }, []);

  const fetchDashboardData = async () => {
    try {
      setLoading(true);
      const [suppliers, rfqs, pos] = await Promise.all([
        supplierAPI.getAll(),
        rfqAPI.getAll(),
        purchaseOrderAPI.getAll()
      ]);
      
      setSuppliersCount(suppliers.length);
      setRfqsCount(rfqs.length);
      setActiveRFQsCount(rfqs.filter(r => r.status === 'PENDING_APPROVAL' || r.status === 'QUOTED' || r.status === 'DRAFT').length);
      setPurchaseOrdersCount(pos.length);
    } catch (error) {
      console.error('Error fetching dashboard data:', error);
    } finally {
      setLoading(false);
    }
  };

  const kpis = [
    {
      title: 'إجمالي الموردين',
      value: loading ? '...' : suppliersCount.toString(),
      change: '',
      trend: 'up' as const,
      color: 'from-blue-500 to-blue-600',
      icon: Warehouse,
      page: 'suppliers'
    },
    {
      title: 'عروض الأسعار النشطة',
      value: loading ? '...' : activeRFQsCount.toString(),
      change: '',
      trend: 'up' as const,
      color: 'from-yellow-500 to-yellow-600',
      icon: FileText,
      page: 'quotations'
    },
    {
      title: 'أوامر الشراء',
      value: loading ? '...' : purchaseOrdersCount.toString(),
      change: '',
      trend: 'up' as const,
      color: 'from-green-500 to-green-600',
      icon: ShoppingCart,
      page: 'purchase-orders'
    },
    {
      title: 'إجمالي طلبات RFQ',
      value: loading ? '...' : rfqsCount.toString(),
      change: '',
      trend: 'up' as const,
      color: 'from-purple-500 to-purple-600',
      icon: DollarSign,
      page: 'quotations'
    },
  ];

  const monthlyData = [
    { month: 'يناير', orders: 45, value: 125000 },
    { month: 'فبراير', orders: 52, value: 145000 },
    { month: 'مارس', orders: 48, value: 132000 },
    { month: 'أبريل', orders: 61, value: 168000 },
    { month: 'مايو', orders: 55, value: 155000 },
    { month: 'يونيو', orders: 67, value: 185000 },
  ];

  const statusData = [
    { name: 'مكتملة', value: 145, color: '#10b981' },
    { name: 'قيد التنفيذ', value: 32, color: '#3b82f6' },
    { name: 'معلقة', value: 18, color: '#f59e0b' },
    { name: 'متأخرة', value: 8, color: '#ef4444' },
  ];

  const recentRequests = [
    { 
      id: 'REQ-2401', 
      branch: 'فرع المعادي',
      branchCode: 'BR-001',
      location: 'القاهرة - المعادي',
      items: [
        { name: 'بانادول أقراص', currentStock: 45, minStock: 100, requested: 150, expiry: '٢٠٢٦-٠٣-١٥' },
        { name: 'أوجمنتين شراب', currentStock: 12, minStock: 50, requested: 80, expiry: '٢٠٢٦-٠١-٢٠' },
        { name: 'فيتامين د كبسولات', currentStock: 8, minStock: 30, requested: 50, expiry: '٢٠٢��-١٢-١٠' },
      ],
      totalItems: 15,
      status: 'pending',
      statusText: 'في الانتظار',
      date: '٢٠٢٥-١١-١٥',
      requestDate: '٢٠٢٥-١١-١٥ ٠٨:٣٠ ص',
      requestedBy: 'د. سارة أحمد',
      reason: 'انخفاض المخزون - مبيعات عالية',
      priority: 'عالي'
    },
    { 
      id: 'REQ-2402', 
      branch: 'فرع المهندسين',
      branchCode: 'BR-002',
      location: 'الجيزة - المهندسين',
      items: [
        { name: 'كونجستال أقراص', currentStock: 25, minStock: 80, requested: 100, expiry: '٢٠٢٦-٠٤-٢٥' },
        { name: 'نيوروبيون حقن', currentStock: 15, minStock: 40, requested: 60, expiry: '٢٠٢٦-٠٢-٠٨' },
      ],
      totalItems: 8,
      status: 'processing',
      statusText: 'قيد المعالجة',
      date: '٢٠٢٥-١١-١٥',
      requestDate: '٢٠٢٥-١١-١٥ ٠٩:١٥ ص',
      approvedDate: '٢٠٢٥-١١-١٥ ٠٠:٣٠ ص',
      requestedBy: 'د. محمد حسن',
      approvedBy: 'مدير المستودع - أحمد علي',
      reason: 'تجديد دوري',
      priority: 'متوسط'
    },
    { 
      id: 'REQ-2403', 
      branch: 'فرع مدينة نصر',
      branchCode: 'BR-003',
      location: 'القاهرة - مدينة نصر',
      items: [
        { name: 'إنس��لين لانتوس', currentStock: 5, minStock: 20, requested: 30, expiry: '٢٠٢٦-٠٦-٣٠' },
        { name: 'جلوكوفاج أقراص', currentStock: 35, minStock: 100, requested: 120, expiry: '٢٠٢٦-٠٥-١٥' },
        { name: 'ليبيتور أقراص', currentStock: 22, minStock: 60, requested: 80, expiry: '٢٠٢٦-٠٤-١٠' },
      ],
      totalItems: 22,
      status: 'completed',
      statusText: 'مكتمل',
      date: '٢٠٢٥-١١-١٤',
      requestDate: '٢٠٢٥-١١-١٤ ٠٧:٤٥ ص',
      approvedDate: '٢٠٢٥-١١-١٤ ٠٨:٣٠ ص',
      completedDate: '٢٠٢٥-١١-١٤ ١٥:٢٠ م',
      requestedBy: 'د. نورا خالد',
      approvedBy: 'مدير المستودع - أحمد علي',
      reason: 'انخفاض حرج - أدوية مزمنة',
      priority: 'عادي'
    },
    { 
      id: 'REQ-2404', 
      branch: 'فرع الزمالك',
      branchCode: 'BR-004',
      location: 'القاهرة - الزمالك',
      items: [
        { name: 'أسبرين أقراص', currentStock: 18, minStock: 60, requested: 100, expiry: '٢٠٢٦-٠٧-٢٠' },
        { name: 'أوميجا ٣ كبسولات', currentStock: 10, minStock: 40, requested: 60, expiry: '٢٠٢٦-٠٨-٠٥' },
      ],
      totalItems: 12,
      status: 'delayed',
      statusText: 'متأخر',
      date: '٢٠٢٥-١١-١٣',
      requestDate: '٢٠٢٥-١١-١٣ ٠٢:٢٠ م',
      requestedBy: 'د. هدى محمود',
      reason: 'تأخر في التسليم من المستودع',
      priority: 'عالي'
    },
  ];

  const getStatusColor = (status: string) => {
    switch (status) {
      case 'pending': return 'bg-yellow-100 text-yellow-800';
      case 'processing': return 'bg-blue-100 text-blue-800';
      case 'completed': return 'bg-green-100 text-green-800';
      case 'delayed': return 'bg-red-100 text-red-800';
      default: return 'bg-gray-100 text-gray-800';
    }
  };

  const getPriorityColor = (priority: string) => {
    switch (priority) {
      case 'عالي': return 'text-red-600 bg-red-50';
      case 'متوسط': return 'text-yellow-600 bg-yellow-50';
      case 'عادي': return 'text-gray-600 bg-gray-50';
      default: return 'text-gray-600 bg-gray-50';
    }
  };

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-gray-900 mb-2">لوحة تحكم المشتريات</h1>
        <p className="text-gray-600">نظرة شاملة على عمليات المشتريات وسلسلة الإمداد</p>
      </div>

      {/* KPI Cards */}
      <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-5 gap-6">
        {kpis.map((kpi, index) => {
          const Icon = kpi.icon;
          return (
            <button
              key={index}
              onClick={() => setActivePage && setActivePage(kpi.page)}
              className={`bg-gradient-to-br ${kpi.color} rounded-2xl p-6 shadow-lg hover:shadow-2xl hover:scale-105 transition-all duration-300 cursor-pointer text-right group relative overflow-hidden`}
            >
              {/* Hover overlay */}
              <div className="absolute inset-0 bg-white opacity-0 group-hover:opacity-10 transition-opacity duration-300"></div>
              
              <div className="relative">
                <div className="flex items-start justify-between mb-4">
                  <div className={`p-3 bg-gradient-to-br ${kpi.color} rounded-xl shadow-lg group-hover:scale-110 transition-transform duration-300`}>
                    <Icon className="w-6 h-6 text-white" />
                  </div>
                  <div className="flex flex-col items-end gap-2">
                    <div className={`flex items-center gap-1 text-sm ${kpi.trend === 'up' ? 'text-green-600' : 'text-red-600'}`}>
                      {kpi.trend === 'up' ? <TrendingUp className="w-4 h-4" /> : <TrendingDown className="w-4 h-4" />}
                      <span>{kpi.change}</span>
                    </div>
                    <ArrowLeft className="w-5 h-5 text-gray-400 group-hover:text-blue-600 group-hover:translate-x-1 transition-all duration-300" />
                  </div>
                </div>
                <div className="text-3xl font-bold text-gray-900 mb-1">{kpi.value}</div>
                <div className="text-sm text-gray-600 group-hover:text-gray-800 transition-colors">{kpi.title}</div>
                <div className="mt-3 text-xs text-blue-600 opacity-0 group-hover:opacity-100 transition-opacity duration-300">
                  اضغط للمزيد من التفاصيل ←
                </div>
              </div>
            </button>
          );
        })}
      </div>

      {/* Charts Row */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        {/* Monthly Orders Chart */}
        <div className="lg:col-span-2 bg-white rounded-2xl p-6 shadow-lg">
          <h3 className="text-gray-900 mb-4">اتجاهات الطلبات الشهرية</h3>
          <ResponsiveContainer width="100%" height={300}>
            <BarChart data={monthlyData}>
              <CartesianGrid strokeDasharray="3 3" stroke="#e5e7eb" />
              <XAxis dataKey="month" stroke="#6b7280" />
              <YAxis stroke="#6b7280" />
              <Tooltip 
                contentStyle={{ 
                  backgroundColor: '#fff', 
                  border: '1px solid #e5e7eb',
                  borderRadius: '8px',
                  direction: 'rtl'
                }}
              />
              <Legend />
              <Bar dataKey="orders" fill="#3b82f6" name="عدد الطلبات" radius={[8, 8, 0, 0]} />
            </BarChart>
          </ResponsiveContainer>
        </div>

        {/* Status Distribution */}
        <div className="bg-white rounded-2xl p-6 shadow-lg">
          <h3 className="text-gray-900 mb-4">توزيع حالات الطلبات</h3>
          <ResponsiveContainer width="100%" height={300}>
            <PieChart>
              <Pie
                data={statusData}
                cx="50%"
                cy="50%"
                innerRadius={60}
                outerRadius={100}
                paddingAngle={5}
                dataKey="value"
              >
                {statusData.map((entry, index) => (
                  <Cell key={`cell-${index}`} fill={entry.color} />
                ))}
              </Pie>
              <Tooltip 
                contentStyle={{ 
                  backgroundColor: '#fff', 
                  border: '1px solid #e5e7eb',
                  borderRadius: '8px',
                  direction: 'rtl'
                }}
              />
            </PieChart>
          </ResponsiveContainer>
          <div className="mt-4 space-y-2">
            {statusData.map((item, index) => (
              <div key={index} className="flex items-center justify-between">
                <div className="flex items-center gap-2">
                  <div className="w-3 h-3 rounded-full" style={{ backgroundColor: item.color }}></div>
                  <span className="text-sm text-gray-600">{item.name}</span>
                </div>
                <span className="text-sm font-medium text-gray-900">{item.value}</span>
              </div>
            ))}
          </div>
        </div>
      </div>

      {/* Recent Requests Table */}
      <div className="bg-white rounded-2xl shadow-lg overflow-hidden">
        <div className="p-6 border-b border-gray-200">
          <h3 className="text-gray-900">طلبات التجديد الأخيرة</h3>
        </div>
        <div className="overflow-x-auto">
          <table className="w-full">
            <thead className="bg-gray-50">
              <tr>
                <th className="px-6 py-3 text-right text-gray-700">رقم الطلب</th>
                <th className="px-6 py-3 text-right text-gray-700">الفرع</th>
                <th className="px-6 py-3 text-right text-gray-700">عدد الأصناف</th>
                <th className="px-6 py-3 text-right text-gray-700">الأولوية</th>
                <th className="px-6 py-3 text-right text-gray-700">التاريخ</th>
                <th className="px-6 py-3 text-right text-gray-700">الحالة</th>
                <th className="px-6 py-3 text-right text-gray-700">الإجراءات</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-gray-200">
              {recentRequests.map((request) => (
                <tr key={request.id} className="hover:bg-gray-50 transition-colors">
                  <td className="px-6 py-4">
                    <span className="font-medium text-gray-900">{request.id}</span>
                  </td>
                  <td className="px-6 py-4 text-gray-600">{request.branch}</td>
                  <td className="px-6 py-4 text-gray-600">{request.totalItems}</td>
                  <td className="px-6 py-4">
                    <span className={`inline-flex px-3 py-1 rounded-full text-xs ${getPriorityColor(request.priority)}`}>
                      {request.priority}
                    </span>
                  </td>
                  <td className="px-6 py-4 text-gray-600">{request.date}</td>
                  <td className="px-6 py-4">
                    <span className={`inline-flex px-3 py-1 rounded-full text-xs ${getStatusColor(request.status)}`}>
                      {request.statusText}
                    </span>
                  </td>
                  <td className="px-6 py-4">
                    <button 
                      onClick={() => setSelectedRequest(request)}
                      className="text-blue-600 hover:text-blue-700 hover:underline text-sm font-medium transition-colors"
                    >
                      عرض التفاصيل
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>

      {/* Detail Modal */}
      {selectedRequest && (
        <div className="fixed inset-0 bg-black bg-opacity-50 flex items-center justify-center z-50 p-4">
          <div className="bg-white rounded-2xl max-w-4xl w-full max-h-[90vh] overflow-y-auto">
            <div className="sticky top-0 bg-white border-b border-gray-200 p-6 flex items-center justify-between">
              <div>
                <h2 className="text-gray-900 mb-1">تفاصيل طلب التجديد</h2>
                <p className="text-gray-600">{selectedRequest.id}</p>
              </div>
              <button
                onClick={() => setSelectedRequest(null)}
                className="text-gray-500 hover:text-gray-700 text-2xl w-8 h-8 flex items-center justify-center rounded-lg hover:bg-gray-100 transition-colors"
              >
                ×
              </button>
            </div>

            <div className="p-6 space-y-6">
              {/* Request Info */}
              <div className="grid grid-cols-2 gap-4">
                <div className="bg-gray-50 rounded-lg p-4">
                  <div className="text-sm text-gray-600 mb-1">الفرع</div>
                  <div className="font-medium text-gray-900">{selectedRequest.branch}</div>
                  <div className="text-sm text-gray-500">{selectedRequest.location}</div>
                </div>
                <div className="bg-gray-50 rounded-lg p-4">
                  <div className="text-sm text-gray-600 mb-1">مقدم الطلب</div>
                  <div className="font-medium text-gray-900">{selectedRequest.requestedBy}</div>
                  <div className="text-sm text-gray-500">{selectedRequest.requestDate}</div>
                </div>
                {selectedRequest.approvedBy && (
                  <div className="bg-gray-50 rounded-lg p-4">
                    <div className="text-sm text-gray-600 mb-1">تمت الموافقة بواسطة</div>
                    <div className="font-medium text-gray-900">{selectedRequest.approvedBy}</div>
                    <div className="text-sm text-gray-500">{selectedRequest.approvedDate}</div>
                  </div>
                )}
                <div className="bg-gray-50 rounded-lg p-4">
                  <div className="text-sm text-gray-600 mb-1">الحالة</div>
                  <div className="flex items-center gap-2">
                    <span className={`inline-flex px-3 py-1 rounded-full text-xs ${getStatusColor(selectedRequest.status)}`}>
                      {selectedRequest.statusText}
                    </span>
                    <span className={`inline-flex px-3 py-1 rounded-full text-xs ${getPriorityColor(selectedRequest.priority)}`}>
                      {selectedRequest.priority}
                    </span>
                  </div>
                </div>
              </div>

              {/* Reason */}
              <div className="bg-amber-50 border border-amber-200 rounded-lg p-4">
                <div className="text-sm text-amber-700 mb-1 font-medium">سبب الطلب:</div>
                <div className="text-sm text-amber-900">{selectedRequest.reason}</div>
              </div>

              {/* Items Table */}
              <div>
                <h3 className="text-gray-900 mb-4">الأصناف المطلوبة ({selectedRequest.items.length})</h3>
                <div className="border border-gray-200 rounded-xl overflow-hidden">
                  <table className="w-full">
                    <thead className="bg-gray-50">
                      <tr>
                        <th className="px-4 py-3 text-right text-gray-700">الصنف</th>
                        <th className="px-4 py-3 text-right text-gray-700">المخزون الحالي</th>
                        <th className="px-4 py-3 text-right text-gray-700">الحد الأدنى</th>
                        <th className="px-4 py-3 text-right text-gray-700">الكمية المطلوبة</th>
                        <th className="px-4 py-3 text-right text-gray-700">تاريخ الصلاحية</th>
                      </tr>
                    </thead>
                    <tbody className="divide-y divide-gray-200">
                      {selectedRequest.items.map((item: any, index: number) => (
                        <tr key={index} className="hover:bg-gray-50">
                          <td className="px-4 py-3 font-medium text-gray-900">{item.name}</td>
                          <td className="px-4 py-3">
                            <span className={`${item.currentStock < item.minStock ? 'text-red-600 font-medium' : 'text-gray-600'}`}>
                              {item.currentStock}
                            </span>
                          </td>
                          <td className="px-4 py-3 text-gray-600">{item.minStock}</td>
                          <td className="px-4 py-3 font-medium text-blue-600">{item.requested}</td>
                          <td className="px-4 py-3 text-gray-600">{item.expiry}</td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              </div>

              {/* Actions */}
              {selectedRequest.status === 'pending' && (
                <div className="flex gap-3 pt-4 border-t border-gray-200">
                  <button className="flex-1 px-6 py-3 bg-green-600 text-white rounded-xl hover:bg-green-700 transition-colors">
                    الموافقة على الطلب
                  </button>
                  <button className="flex-1 px-6 py-3 bg-red-600 text-white rounded-xl hover:bg-red-700 transition-colors">
                    رفض الطلب
                  </button>
                </div>
              )}
            </div>
          </div>
        </div>
      )}
    </div>
  );
}