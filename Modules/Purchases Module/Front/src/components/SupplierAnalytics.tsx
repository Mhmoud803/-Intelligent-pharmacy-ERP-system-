import { Star, TrendingUp, TrendingDown, Package, Clock, CheckCircle, AlertTriangle } from 'lucide-react';
import { BarChart, Bar, LineChart, Line, RadarChart, PolarGrid, PolarAngleAxis, PolarRadiusAxis, Radar, XAxis, YAxis, CartesianGrid, Tooltip, Legend, ResponsiveContainer } from 'recharts';

export function SupplierAnalytics() {
  const suppliers = [
    {
      name: 'شركة النهضة للأدوية',
      rating: 4.8,
      totalOrders: 145,
      totalValue: 2850000,
      onTimeDelivery: 96,
      qualityScore: 98,
      priceCompetitiveness: 92,
      responseTime: 1.2,
      defectRate: 2,
      trend: 'up',
      performance: [
        { metric: 'التسليم في الموعد', score: 96 },
        { metric: 'الجودة', score: 98 },
        { metric: 'السعر', score: 92 },
        { metric: 'الاستجابة', score: 95 },
        { metric: 'التعبئة', score: 97 },
      ]
    },
    {
      name: 'مجموعة الدلتا الطبية',
      rating: 4.6,
      totalOrders: 128,
      totalValue: 2320000,
      onTimeDelivery: 94,
      qualityScore: 96,
      priceCompetitiveness: 95,
      responseTime: 1.8,
      defectRate: 3,
      trend: 'up',
      performance: [
        { metric: 'التسليم في الموعد', score: 94 },
        { metric: 'الجودة', score: 96 },
        { metric: 'السعر', score: 95 },
        { metric: 'الاستجابة', score: 88 },
        { metric: 'التعبئة', score: 95 },
      ]
    },
    {
      name: 'الشركة المصرية للتجارة الدوائية',
      rating: 4.5,
      totalOrders: 98,
      totalValue: 1890000,
      onTimeDelivery: 88,
      qualityScore: 94,
      priceCompetitiveness: 88,
      responseTime: 2.5,
      defectRate: 5,
      trend: 'down',
      performance: [
        { metric: 'التسليم في الموعد', score: 88 },
        { metric: 'الجودة', score: 94 },
        { metric: 'السعر', score: 88 },
        { metric: 'الاستجابة', score: 82 },
        { metric: 'التعبئة', score: 90 },
      ]
    },
    {
      name: 'شركة الشفاء للمستلزمات الطبية',
      rating: 4.3,
      totalOrders: 76,
      totalValue: 1420000,
      onTimeDelivery: 85,
      qualityScore: 91,
      priceCompetitiveness: 90,
      responseTime: 3.2,
      defectRate: 7,
      trend: 'stable',
      performance: [
        { metric: 'التسليم في الموعد', score: 85 },
        { metric: 'الجودة', score: 91 },
        { metric: 'السعر', score: 90 },
        { metric: 'الاستجابة', score: 78 },
        { metric: 'التعبئة', score: 88 },
      ]
    },
  ];

  const monthlyComparison = [
    { month: 'يناير', 'شركة النهضة': 195000, 'مجموعة الدلتا': 182000, 'الشركة المصرية': 145000 },
    { month: 'فبراير', 'شركة النهضة': 210000, 'مجموعة الدلتا': 175000, 'الشركة المصرية': 152000 },
    { month: 'مارس', 'شركة النهضة': 225000, 'مجموعة الدلتا': 198000, 'الشركة المصرية': 168000 },
    { month: 'أبريل', 'شركة النهضة': 238000, 'مجموعة الدلتا': 205000, 'الشركة المصرية': 155000 },
    { month: 'مايو', 'شركة النهضة': 245000, 'مجموعة الدلتا': 215000, 'الشركة المصرية': 178000 },
    { month: 'يونيو', 'شركة النهضة': 252000, 'مجموعة الدلتا': 228000, 'الشركة المصرية': 185000 },
  ];

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-gray-900 mb-2">تحليلات أداء الموردين</h1>
        <p className="text-gray-600">مقارنة شاملة لأداء الموردين لتسهيل اتخاذ القرارات</p>
      </div>

      {/* Info Banner */}
      <div className="bg-gradient-to-r from-indigo-50 to-purple-50 border border-indigo-200 rounded-xl p-4">
        <div className="flex items-start gap-3">
          <TrendingUp className="w-5 h-5 text-indigo-600 flex-shrink-0 mt-0.5" />
          <div>
            <p className="text-indigo-900 font-medium mb-1">تتبع الأداء التلقائي</p>
            <p className="text-indigo-700 text-sm">
              يقوم النظام تلقائياً بتتبع وتسجيل جميع مقاييس أداء الموردين: التسليم في الموعد، الجودة، التسعير التنافسي، 
              وقت الاستجابة، ومعدل العيوب. يتم استخدام هذه البيانات في عملية اختيار الموردين تلقائياً عند طلبات الشراء المستقبلية.
            </p>
          </div>
        </div>
      </div>

      {/* Top Suppliers Cards */}
      <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-6">
        {suppliers.map((supplier, index) => (
          <div key={index} className="bg-white rounded-2xl p-6 shadow-lg hover:shadow-xl transition-all border border-gray-200">
            <div className="flex items-start justify-between mb-4">
              <div className="flex items-center gap-2">
                <div className="w-12 h-12 bg-gradient-to-br from-blue-500 to-purple-600 rounded-xl flex items-center justify-center">
                  <span className="text-white font-bold text-lg">{index + 1}</span>
                </div>
                <div className="flex items-center gap-1">
                  <Star className="w-5 h-5 text-yellow-500 fill-yellow-500" />
                  <span className="font-bold text-gray-900">{supplier.rating}</span>
                </div>
              </div>
              {supplier.trend === 'up' ? (
                <div className="flex items-center gap-1 text-green-600 text-sm">
                  <TrendingUp className="w-4 h-4" />
                  <span>↑</span>
                </div>
              ) : supplier.trend === 'down' ? (
                <div className="flex items-center gap-1 text-red-600 text-sm">
                  <TrendingDown className="w-4 h-4" />
                  <span>↓</span>
                </div>
              ) : (
                <div className="text-gray-400 text-sm">−</div>
              )}
            </div>

            <h3 className="font-bold text-gray-900 mb-4 line-clamp-2 min-h-[3rem]">{supplier.name}</h3>

            <div className="space-y-3">
              <div className="flex items-center justify-between text-sm">
                <span className="text-gray-600">إجمالي الطلبات</span>
                <span className="font-bold text-gray-900">{supplier.totalOrders}</span>
              </div>
              <div className="flex items-center justify-between text-sm">
                <span className="text-gray-600">القيمة الإجمالية</span>
                <span className="font-bold text-green-600">{(supplier.totalValue / 1000).toFixed(0)}K ج.م</span>
              </div>
              <div className="pt-3 border-t border-gray-200">
                <div className="flex items-center justify-between text-xs mb-2">
                  <span className="text-gray-600">التسليم في الموعد</span>
                  <span className="font-medium text-gray-900">{supplier.onTimeDelivery}%</span>
                </div>
                <div className="h-2 bg-gray-200 rounded-full overflow-hidden">
                  <div
                    className={`h-full rounded-full ${
                      supplier.onTimeDelivery >= 95 ? 'bg-green-500' :
                      supplier.onTimeDelivery >= 85 ? 'bg-yellow-500' : 'bg-red-500'
                    }`}
                    style={{ width: `${supplier.onTimeDelivery}%` }}
                  ></div>
                </div>
              </div>
            </div>
          </div>
        ))}
      </div>

      {/* Performance Comparison Charts */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        {/* Monthly Value Comparison */}
        <div className="bg-white rounded-2xl p-6 shadow-lg">
          <h3 className="text-gray-900 mb-4">المقارنة الشهرية - القيمة</h3>
          <ResponsiveContainer width="100%" height={300}>
            <LineChart data={monthlyComparison}>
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
              <Line type="monotone" dataKey="شركة النهضة" stroke="#3b82f6" strokeWidth={2} />
              <Line type="monotone" dataKey="مجموعة الدلتا" stroke="#8b5cf6" strokeWidth={2} />
              <Line type="monotone" dataKey="الشركة المصرية" stroke="#10b981" strokeWidth={2} />
            </LineChart>
          </ResponsiveContainer>
        </div>

        {/* Top Supplier Radar */}
        <div className="bg-white rounded-2xl p-6 shadow-lg">
          <h3 className="text-gray-900 mb-4">تحليل أداء المورد الأول</h3>
          <ResponsiveContainer width="100%" height={300}>
            <RadarChart data={suppliers[0].performance}>
              <PolarGrid stroke="#e5e7eb" />
              <PolarAngleAxis dataKey="metric" stroke="#6b7280" />
              <PolarRadiusAxis angle={90} domain={[0, 100]} stroke="#6b7280" />
              <Radar
                name={suppliers[0].name}
                dataKey="score"
                stroke="#3b82f6"
                fill="#3b82f6"
                fillOpacity={0.3}
              />
              <Tooltip
                contentStyle={{
                  backgroundColor: '#fff',
                  border: '1px solid #e5e7eb',
                  borderRadius: '8px',
                  direction: 'rtl'
                }}
              />
            </RadarChart>
          </ResponsiveContainer>
        </div>
      </div>

      {/* Detailed Comparison Table */}
      <div className="bg-white rounded-2xl shadow-lg overflow-hidden">
        <div className="p-6 border-b border-gray-200">
          <h3 className="text-gray-900">مقارنة تفصيلية للموردين</h3>
        </div>
        <div className="overflow-x-auto">
          <table className="w-full">
            <thead className="bg-gray-50">
              <tr>
                <th className="px-6 py-3 text-right text-gray-700">المورد</th>
                <th className="px-6 py-3 text-right text-gray-700">التقييم</th>
                <th className="px-6 py-3 text-right text-gray-700">عدد الطلبات</th>
                <th className="px-6 py-3 text-right text-gray-700">القيمة الإجمالية</th>
                <th className="px-6 py-3 text-right text-gray-700">التسليم في الموعد</th>
                <th className="px-6 py-3 text-right text-gray-700">درجة الجودة</th>
                <th className="px-6 py-3 text-right text-gray-700">التنافسية السعرية</th>
                <th className="px-6 py-3 text-right text-gray-700">وقت الاستجابة</th>
                <th className="px-6 py-3 text-right text-gray-700">معدل العيوب</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-gray-200">
              {suppliers.map((supplier, index) => (
                <tr key={index} className="hover:bg-gray-50 transition-colors">
                  <td className="px-6 py-4">
                    <div className="font-medium text-gray-900">{supplier.name}</div>
                  </td>
                  <td className="px-6 py-4">
                    <div className="flex items-center gap-1">
                      <Star className="w-4 h-4 text-yellow-500 fill-yellow-500" />
                      <span className="font-medium text-gray-900">{supplier.rating}</span>
                    </div>
                  </td>
                  <td className="px-6 py-4 text-gray-600">{supplier.totalOrders}</td>
                  <td className="px-6 py-4 font-medium text-green-600">
                    {supplier.totalValue.toLocaleString()} ج.م
                  </td>
                  <td className="px-6 py-4">
                    <div className="flex items-center gap-2">
                      <span className={`font-medium ${
                        supplier.onTimeDelivery >= 95 ? 'text-green-600' :
                        supplier.onTimeDelivery >= 85 ? 'text-yellow-600' : 'text-red-600'
                      }`}>
                        {supplier.onTimeDelivery}%
                      </span>
                    </div>
                  </td>
                  <td className="px-6 py-4">
                    <span className="font-medium text-gray-900">{supplier.qualityScore}%</span>
                  </td>
                  <td className="px-6 py-4">
                    <span className="font-medium text-gray-900">{supplier.priceCompetitiveness}%</span>
                  </td>
                  <td className="px-6 py-4">
                    <span className="text-gray-600">{supplier.responseTime} ساعة</span>
                  </td>
                  <td className="px-6 py-4">
                    <span className={`font-medium ${
                      supplier.defectRate <= 3 ? 'text-green-600' :
                      supplier.defectRate <= 5 ? 'text-yellow-600' : 'text-red-600'
                    }`}>
                      {supplier.defectRate}%
                    </span>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>

      {/* Performance Indicators */}
      <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
        <div className="bg-white rounded-2xl p-6 shadow-lg">
          <div className="flex items-center gap-3 mb-4">
            <div className="p-3 bg-green-100 rounded-xl">
              <CheckCircle className="w-6 h-6 text-green-600" />
            </div>
            <div>
              <div className="text-sm text-gray-600">متوسط التسليم في الموعد</div>
              <div className="text-2xl font-bold text-gray-900">91%</div>
            </div>
          </div>
          <p className="text-sm text-gray-600">عبر جميع الموردين في آخر ٦ أشهر</p>
        </div>

        <div className="bg-white rounded-2xl p-6 shadow-lg">
          <div className="flex items-center gap-3 mb-4">
            <div className="p-3 bg-blue-100 rounded-xl">
              <Package className="w-6 h-6 text-blue-600" />
            </div>
            <div>
              <div className="text-sm text-gray-600">متوسط الجودة</div>
              <div className="text-2xl font-bold text-gray-900">95%</div>
            </div>
          </div>
          <p className="text-sm text-gray-600">معدل قبول الشحنات من المرة الأولى</p>
        </div>

        <div className="bg-white rounded-2xl p-6 shadow-lg">
          <div className="flex items-center gap-3 mb-4">
            <div className="p-3 bg-yellow-100 rounded-xl">
              <Clock className="w-6 h-6 text-yellow-600" />
            </div>
            <div>
              <div className="text-sm text-gray-600">متوسط وقت الاستجابة</div>
              <div className="text-2xl font-bold text-gray-900">2.2 ساعة</div>
            </div>
          </div>
          <p className="text-sm text-gray-600">الوقت المستغرق للرد على طلبات الأسعار</p>
        </div>
      </div>
    </div>
  );
}
