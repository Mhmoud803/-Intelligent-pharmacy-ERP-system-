import { useState } from 'react';
import { FileText, Download, Calendar, Filter, TrendingUp, Package, DollarSign, Clock, CheckCircle } from 'lucide-react';
import { BarChart, Bar, LineChart, Line, PieChart, Pie, Cell, XAxis, YAxis, CartesianGrid, Tooltip, Legend, ResponsiveContainer } from 'recharts';

export function SupplyChainReports() {
  const [selectedPeriod, setSelectedPeriod] = useState('month');
  const [selectedNode, setSelectedNode] = useState('all');

  const summaryData = {
    totalReplenishments: 156,
    totalTransfers: 142,
    totalPurchaseOrders: 48,
    totalValue: 8450000,
    avgLeadTime: 3.2,
    onTimeDelivery: 91,
    qualityAcceptance: 94,
    returnRate: 2.8
  };

  const nodePerformance = [
    {
      node: 'العقدة الشمالية',
      branches: 12,
      replenishments: 45,
      transfers: 42,
      purchaseOrders: 15,
      totalValue: 2850000,
      efficiency: 94
    },
    {
      node: 'العقدة الشرقية',
      branches: 10,
      replenishments: 38,
      transfers: 35,
      purchaseOrders: 12,
      totalValue: 2320000,
      efficiency: 91
    },
    {
      node: 'العقدة الغربية',
      branches: 8,
      replenishments: 42,
      transfers: 38,
      purchaseOrders: 13,
      totalValue: 2180000,
      efficiency: 89
    },
    {
      node: 'العقدة الجنوبية',
      branches: 6,
      replenishments: 31,
      transfers: 27,
      purchaseOrders: 8,
      totalValue: 1100000,
      efficiency: 87
    },
  ];

  const monthlyTrends = [
    { month: 'يناير', replenishments: 125, transfers: 118, orders: 42, value: 1250000 },
    { month: 'فبراير', replenishments: 132, transfers: 125, orders: 45, value: 1320000 },
    { month: 'مارس', replenishments: 145, transfers: 138, orders: 48, value: 1450000 },
    { month: 'أبريل', replenishments: 138, transfers: 132, orders: 46, value: 1380000 },
    { month: 'مايو', replenishments: 152, transfers: 145, orders: 51, value: 1520000 },
    { month: 'يونيو', replenishments: 156, transfers: 142, orders: 48, value: 1530000 },
  ];

  const categoryBreakdown = [
    { category: 'أدوية البرد والإنفلونزا', value: 2450000, percentage: 29, color: '#3b82f6' },
    { category: 'أدوية مزمنة', value: 2120000, percentage: 25, color: '#8b5cf6' },
    { category: 'فيتامينات ومكملات', value: 1690000, percentage: 20, color: '#10b981' },
    { category: 'المضادات الحيوية', value: 1350000, percentage: 16, color: '#f59e0b' },
    { category: 'أخرى', value: 840000, percentage: 10, color: '#6b7280' },
  ];

  const complianceMetrics = [
    { metric: 'مطابقة درجة الحرارة', score: 98, status: 'excellent' },
    { metric: 'صحة الدفعات', score: 96, status: 'excellent' },
    { metric: 'سلامة التعبئة', score: 93, status: 'good' },
    { metric: 'توثيق كامل', score: 91, status: 'good' },
    { metric: 'تتبع الشحنات', score: 89, status: 'good' },
  ];

  const getStatusColor = (status: string) => {
    switch (status) {
      case 'excellent': return 'bg-green-100 text-green-800';
      case 'good': return 'bg-blue-100 text-blue-800';
      case 'fair': return 'bg-yellow-100 text-yellow-800';
      case 'poor': return 'bg-red-100 text-red-800';
      default: return 'bg-gray-100 text-gray-800';
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-gray-900 mb-2">تقارير سلسلة الإمداد</h1>
          <p className="text-gray-600">تقرير شامل لجميع العمليات والأنشطة</p>
        </div>
        <button className="flex items-center gap-2 px-4 py-2 bg-blue-600 text-white rounded-lg hover:bg-blue-700 transition-colors shadow-lg">
          <Download className="w-5 h-5" />
          <span>تصدير التقرير الكامل</span>
        </button>
      </div>

      {/* Info Banner */}
      <div className="bg-gradient-to-r from-teal-50 to-cyan-50 border border-teal-200 rounded-xl p-4">
        <div className="flex items-start gap-3">
          <FileText className="w-5 h-5 text-teal-600 flex-shrink-0 mt-0.5" />
          <div>
            <p className="text-teal-900 font-medium mb-1">التقرير الشامل التلقائي</p>
            <p className="text-teal-700 text-sm">
              بعد اكتمال جميع عمليات النقل والمشتريات والدفعات، يقوم النظام تلقائياً بإنشاء تقرير شامل يلخص جميع الأنشطة: 
              طلبات التجديد من الفروع، عمليات النقل الداخلي، أوامر الشراء، الاستلام، المدفوعات، ونتائج مراقبة الجودة. 
              يتم مراجعة التقرير من قبل مدير الصيدلية لتقييم الكفاءة التشغيلية، ومن قبل مسؤول الامتثال للتحقق من مطابقة اللوائح.
            </p>
          </div>
        </div>
      </div>

      {/* Filters */}
      <div className="bg-white rounded-xl p-4 shadow-lg">
        <div className="flex flex-col md:flex-row gap-4">
          <div className="flex-1">
            <label className="block text-sm font-medium text-gray-700 mb-2">الفترة الزمنية</label>
            <select
              value={selectedPeriod}
              onChange={(e) => setSelectedPeriod(e.target.value)}
              className="w-full px-4 py-2 border border-gray-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-blue-500"
            >
              <option value="week">آخر أسبوع</option>
              <option value="month">آخر شهر</option>
              <option value="quarter">آخر ربع سنة</option>
              <option value="year">آخر سنة</option>
            </select>
          </div>
          <div className="flex-1">
            <label className="block text-sm font-medium text-gray-700 mb-2">العقدة</label>
            <select
              value={selectedNode}
              onChange={(e) => setSelectedNode(e.target.value)}
              className="w-full px-4 py-2 border border-gray-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-blue-500"
            >
              <option value="all">جميع العقد</option>
              <option value="north">العقدة الشمالية</option>
              <option value="east">العقدة الشرقية</option>
              <option value="west">العقدة الغربية</option>
              <option value="south">العقدة الجنوبية</option>
            </select>
          </div>
          <div className="flex items-end">
            <button className="w-full px-6 py-2 bg-blue-600 text-white rounded-lg hover:bg-blue-700 transition-colors flex items-center justify-center gap-2">
              <Filter className="w-5 h-5" />
              <span>تطبيق الفلاتر</span>
            </button>
          </div>
        </div>
      </div>

      {/* Summary KPIs */}
      <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-6">
        <div className="bg-white rounded-2xl p-6 shadow-lg">
          <div className="flex items-center gap-3 mb-4">
            <div className="p-3 bg-blue-100 rounded-xl">
              <Package className="w-6 h-6 text-blue-600" />
            </div>
            <div>
              <div className="text-sm text-gray-600">طلبات التجديد</div>
              <div className="text-2xl font-bold text-gray-900">{summaryData.totalReplenishments}</div>
            </div>
          </div>
          <div className="text-xs text-gray-500">عمليات نقل داخلي: {summaryData.totalTransfers}</div>
        </div>

        <div className="bg-white rounded-2xl p-6 shadow-lg">
          <div className="flex items-center gap-3 mb-4">
            <div className="p-3 bg-green-100 rounded-xl">
              <DollarSign className="w-6 h-6 text-green-600" />
            </div>
            <div>
              <div className="text-sm text-gray-600">القيمة الإجمالية</div>
              <div className="text-2xl font-bold text-gray-900">{(summaryData.totalValue / 1000000).toFixed(1)}M</div>
            </div>
          </div>
          <div className="text-xs text-gray-500">أوامر شراء: {summaryData.totalPurchaseOrders}</div>
        </div>

        <div className="bg-white rounded-2xl p-6 shadow-lg">
          <div className="flex items-center gap-3 mb-4">
            <div className="p-3 bg-purple-100 rounded-xl">
              <Clock className="w-6 h-6 text-purple-600" />
            </div>
            <div>
              <div className="text-sm text-gray-600">متوسط وقت التسليم</div>
              <div className="text-2xl font-bold text-gray-900">{summaryData.avgLeadTime} يوم</div>
            </div>
          </div>
          <div className="text-xs text-gray-500">التسليم في الموعد: {summaryData.onTimeDelivery}%</div>
        </div>

        <div className="bg-white rounded-2xl p-6 shadow-lg">
          <div className="flex items-center gap-3 mb-4">
            <div className="p-3 bg-yellow-100 rounded-xl">
              <CheckCircle className="w-6 h-6 text-yellow-600" />
            </div>
            <div>
              <div className="text-sm text-gray-600">قبول الجودة</div>
              <div className="text-2xl font-bold text-gray-900">{summaryData.qualityAcceptance}%</div>
            </div>
          </div>
          <div className="text-xs text-gray-500">معدل الإرجاع: {summaryData.returnRate}%</div>
        </div>
      </div>

      {/* Charts Row */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        {/* Monthly Trends */}
        <div className="lg:col-span-2 bg-white rounded-2xl p-6 shadow-lg">
          <h3 className="text-gray-900 mb-4">الاتجاهات الشهرية</h3>
          <ResponsiveContainer width="100%" height={300}>
            <LineChart data={monthlyTrends}>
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
              <Line type="monotone" dataKey="replenishments" stroke="#3b82f6" strokeWidth={2} name="طلبات التجديد" />
              <Line type="monotone" dataKey="transfers" stroke="#8b5cf6" strokeWidth={2} name="عمليات النقل" />
              <Line type="monotone" dataKey="orders" stroke="#10b981" strokeWidth={2} name="أوامر الشراء" />
            </LineChart>
          </ResponsiveContainer>
        </div>

        {/* Category Breakdown */}
        <div className="bg-white rounded-2xl p-6 shadow-lg">
          <h3 className="text-gray-900 mb-4">توزيع الفئات</h3>
          <ResponsiveContainer width="100%" height={300}>
            <PieChart>
              <Pie
                data={categoryBreakdown}
                cx="50%"
                cy="50%"
                outerRadius={80}
                paddingAngle={2}
                dataKey="value"
              >
                {categoryBreakdown.map((entry, index) => (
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
            {categoryBreakdown.map((item, index) => (
              <div key={index} className="flex items-center justify-between text-xs">
                <div className="flex items-center gap-2">
                  <div className="w-3 h-3 rounded-full" style={{ backgroundColor: item.color }}></div>
                  <span className="text-gray-600">{item.category}</span>
                </div>
                <span className="font-medium text-gray-900">{item.percentage}%</span>
              </div>
            ))}
          </div>
        </div>
      </div>

      {/* Node Performance */}
      <div className="bg-white rounded-2xl shadow-lg overflow-hidden">
        <div className="p-6 border-b border-gray-200">
          <h3 className="text-gray-900">أداء العقد</h3>
        </div>
        <div className="overflow-x-auto">
          <table className="w-full">
            <thead className="bg-gray-50">
              <tr>
                <th className="px-6 py-3 text-right text-gray-700">العقدة</th>
                <th className="px-6 py-3 text-right text-gray-700">عدد الفروع</th>
                <th className="px-6 py-3 text-right text-gray-700">طلبات التجديد</th>
                <th className="px-6 py-3 text-right text-gray-700">عمليات النقل</th>
                <th className="px-6 py-3 text-right text-gray-700">أوامر الشراء</th>
                <th className="px-6 py-3 text-right text-gray-700">القيمة الإجمالية</th>
                <th className="px-6 py-3 text-right text-gray-700">الكفاءة</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-gray-200">
              {nodePerformance.map((node, index) => (
                <tr key={index} className="hover:bg-gray-50 transition-colors">
                  <td className="px-6 py-4 font-medium text-gray-900">{node.node}</td>
                  <td className="px-6 py-4 text-gray-600">{node.branches}</td>
                  <td className="px-6 py-4 text-gray-600">{node.replenishments}</td>
                  <td className="px-6 py-4 text-gray-600">{node.transfers}</td>
                  <td className="px-6 py-4 text-gray-600">{node.purchaseOrders}</td>
                  <td className="px-6 py-4 font-medium text-green-600">
                    {node.totalValue.toLocaleString()} ج.م
                  </td>
                  <td className="px-6 py-4">
                    <div className="flex items-center gap-2">
                      <div className="flex-1 max-w-[80px] h-2 bg-gray-200 rounded-full overflow-hidden">
                        <div
                          className={`h-full rounded-full ${
                            node.efficiency >= 90 ? 'bg-green-500' :
                            node.efficiency >= 80 ? 'bg-blue-500' : 'bg-yellow-500'
                          }`}
                          style={{ width: `${node.efficiency}%` }}
                        ></div>
                      </div>
                      <span className="text-sm font-medium text-gray-900">{node.efficiency}%</span>
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>

      {/* Compliance Metrics */}
      <div className="bg-white rounded-2xl p-6 shadow-lg">
        <div className="flex items-center justify-between mb-6">
          <h3 className="text-gray-900">مقاييس الامتثال والجودة</h3>
          <span className="text-sm text-gray-600">مراجعة مسؤول الامتثال</span>
        </div>
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-5 gap-4">
          {complianceMetrics.map((metric, index) => (
            <div key={index} className="bg-gray-50 rounded-xl p-4">
              <div className="text-sm text-gray-600 mb-2">{metric.metric}</div>
              <div className="flex items-end gap-2 mb-2">
                <div className="text-3xl font-bold text-gray-900">{metric.score}</div>
                <div className="text-sm text-gray-500 mb-1">%</div>
              </div>
              <span className={`inline-flex px-2 py-1 rounded-full text-xs ${getStatusColor(metric.status)}`}>
                {metric.status === 'excellent' ? 'ممتاز' :
                 metric.status === 'good' ? 'جيد جداً' :
                 metric.status === 'fair' ? 'جيد' : 'يحتاج تحسين'}
              </span>
            </div>
          ))}
        </div>
      </div>

      {/* Export Options */}
      <div className="bg-gradient-to-r from-blue-50 to-purple-50 rounded-xl p-6 border border-blue-200">
        <h3 className="text-gray-900 mb-4">خيارات التصدير</h3>
        <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
          <button className="flex items-center justify-center gap-2 px-4 py-3 bg-white border border-gray-300 rounded-lg hover:bg-gray-50 transition-colors">
            <FileText className="w-5 h-5 text-blue-600" />
            <span className="text-gray-900">تقرير PDF مفصل</span>
          </button>
          <button className="flex items-center justify-center gap-2 px-4 py-3 bg-white border border-gray-300 rounded-lg hover:bg-gray-50 transition-colors">
            <Download className="w-5 h-5 text-green-600" />
            <span className="text-gray-900">جدول Excel</span>
          </button>
          <button className="flex items-center justify-center gap-2 px-4 py-3 bg-white border border-gray-300 rounded-lg hover:bg-gray-50 transition-colors">
            <TrendingUp className="w-5 h-5 text-purple-600" />
            <span className="text-gray-900">تقرير تحليلي</span>
          </button>
        </div>
      </div>

      {/* Approval Section */}
      <div className="bg-white rounded-xl p-6 shadow-lg border-2 border-green-200">
        <div className="flex items-start justify-between">
          <div>
            <h3 className="text-gray-900 mb-2">الموافقة والمراجعة</h3>
            <p className="text-gray-600 mb-4">
              بعد مراجعة التقرير الشامل، يمكن للمسؤولين الموافقة على خطط المشتريات المستقبلية والتأكد من الامتثال للوائح.
            </p>
            <div className="flex gap-3">
              <button className="px-6 py-2 bg-green-600 text-white rounded-lg hover:bg-green-700 transition-colors">
                الموافقة على التقرير - مدير الصيدلية
              </button>
              <button className="px-6 py-2 bg-blue-600 text-white rounded-lg hover:bg-blue-700 transition-colors">
                تأكيد الامتثال - مسؤول الامتثال
              </button>
            </div>
          </div>
          <CheckCircle className="w-12 h-12 text-green-600" />
        </div>
      </div>
    </div>
  );
}
