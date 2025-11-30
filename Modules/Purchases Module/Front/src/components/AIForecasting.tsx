import { Brain, TrendingUp, AlertCircle, Calendar, Package, Zap } from 'lucide-react';
import { LineChart, Line, BarChart, Bar, AreaChart, Area, XAxis, YAxis, CartesianGrid, Tooltip, Legend, ResponsiveContainer } from 'recharts';

export function AIForecasting() {
  const forecastData = [
    {
      week: 'الأسبوع ١',
      actual: 125000,
      predicted: null,
      upper: null,
      lower: null
    },
    {
      week: 'الأسبوع ٢',
      actual: 132000,
      predicted: null,
      upper: null,
      lower: null
    },
    {
      week: 'الأسبوع ٣',
      actual: 145000,
      predicted: null,
      upper: null,
      lower: null
    },
    {
      week: 'الأسبوع ٤',
      actual: 138000,
      predicted: null,
      upper: null,
      lower: null
    },
    {
      week: 'الأسبوع ٥',
      actual: null,
      predicted: 152000,
      upper: 165000,
      lower: 139000
    },
    {
      week: 'الأسبوع ٦',
      actual: null,
      predicted: 168000,
      upper: 182000,
      lower: 154000
    },
    {
      week: 'الأسبوع ٧',
      actual: null,
      predicted: 175000,
      upper: 191000,
      lower: 159000
    },
    {
      week: 'الأسبوع ٨',
      actual: null,
      predicted: 182000,
      upper: 198000,
      lower: 166000
    },
  ];

  const medicineForecast = [
    {
      name: 'بانادول أقراص',
      currentStock: 450,
      avgWeeklySales: 125,
      predictedDemand: 180,
      recommendedOrder: 250,
      confidence: 92,
      reason: 'موسم الشتاء - زيادة حالات الإنفلونزا',
      priority: 'عالي',
      trend: 'up'
    },
    {
      name: 'كونجستال أقراص',
      currentStock: 280,
      avgWeeklySales: 95,
      predictedDemand: 145,
      recommendedOrder: 200,
      confidence: 88,
      reason: 'موسم البرد - الطلب المتزايد',
      priority: 'عالي',
      trend: 'up'
    },
    {
      name: 'إنسولين لانتوس',
      currentStock: 85,
      avgWeeklySales: 42,
      predictedDemand: 45,
      recommendedOrder: 80,
      confidence: 95,
      reason: 'طلب مستقر - مرضى مزمنين',
      priority: 'متوسط',
      trend: 'stable'
    },
    {
      name: 'فيتامين د كبسولات',
      currentStock: 320,
      avgWeeklySales: 65,
      predictedDemand: 95,
      recommendedOrder: 150,
      confidence: 85,
      reason: 'فصل الشتاء - نقص التعرض للشمس',
      priority: 'متوسط',
      trend: 'up'
    },
    {
      name: 'أوميجا ٣ كبسولات',
      currentStock: 420,
      avgWeeklySales: 75,
      predictedDemand: 65,
      recommendedOrder: 100,
      confidence: 78,
      reason: 'انخفاض طفيف في الطلب',
      priority: 'عادي',
      trend: 'down'
    },
  ];

  const seasonalPatterns = [
    { month: 'يناير', 'أدوية البرد': 185, 'فيتامينات': 125, 'أدوية مزمنة': 95 },
    { month: 'فبراير', 'أدوية البرد': 175, 'فيتامينات': 130, 'أدوية مزمنة': 98 },
    { month: 'مارس', 'أدوية البرد': 145, 'فيتامينات': 140, 'أدوية مزمنة': 102 },
    { month: 'أبريل', 'أدوية البرد': 95, 'فيتامينات': 135, 'أدوية مزمنة': 100 },
    { month: 'مايو', 'أدوية البرد': 65, 'فيتامينات': 125, 'أدوية مزمنة': 98 },
    { month: 'يونيو', 'أدوية البرد': 55, 'فيتامينات': 115, 'أدوية مزمنة': 96 },
  ];

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-gray-900 mb-2">التنبؤ الذكي بالاحتياجات</h1>
        <p className="text-gray-600">استخدام الذكاء الاصطناعي للتنبؤ بالطلب المستقبلي</p>
      </div>

      {/* Info Banner */}
      <div className="bg-gradient-to-r from-purple-50 via-pink-50 to-blue-50 border border-purple-200 rounded-xl p-4">
        <div className="flex items-start gap-3">
          <Brain className="w-6 h-6 text-purple-600 flex-shrink-0 mt-0.5" />
          <div>
            <p className="text-purple-900 font-medium mb-1">كيف يعمل نظام التنبؤ الذكي؟</p>
            <div className="text-purple-700 text-sm space-y-1">
              <p>يقوم النظام تلقائياً بتحليل:</p>
              <p>• <strong>البيانات التاريخية:</strong> سجلات المبيعات ومستويات المخزون للسنوات السابقة</p>
              <p>• <strong>الأنماط الموسمية:</strong> اتجاهات الطلب حسب الفصول والمواسم (مثل موسم الإنفلونزا)</p>
              <p>• <strong>اتجاهات الأمراض:</strong> زيادة حالات معينة في المنطقة</p>
              <p>• <strong>العوامل الخارجية:</strong> الطقس، الأحداث، والحملات الصحية</p>
              <p className="mt-2">يتم إنشاء طلبات تجديد تلقائية أو تنبيهات للمسؤول مع الكميات والتوقيت الموصى به.</p>
            </div>
          </div>
        </div>
      </div>

      {/* AI Insights Cards */}
      <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
        <div className="bg-gradient-to-br from-blue-500 to-blue-600 rounded-2xl p-6 text-white shadow-xl">
          <div className="flex items-center gap-3 mb-4">
            <div className="p-3 bg-white bg-opacity-20 rounded-xl">
              <Zap className="w-6 h-6" />
            </div>
            <div>
              <div className="text-sm opacity-90">دقة التنبؤ</div>
              <div className="text-3xl font-bold">89%</div>
            </div>
          </div>
          <p className="text-sm opacity-90">متوسط دقة التنبؤات خلال الربع الأخير</p>
        </div>

        <div className="bg-gradient-to-br from-green-500 to-green-600 rounded-2xl p-6 text-white shadow-xl">
          <div className="flex items-center gap-3 mb-4">
            <div className="p-3 bg-white bg-opacity-20 rounded-xl">
              <TrendingUp className="w-6 h-6" />
            </div>
            <div>
              <div className="text-sm opacity-90">التوفير المحقق</div>
              <div className="text-3xl font-bold">٣٢٥K</div>
            </div>
          </div>
          <p className="text-sm opacity-90">توفير في تكاليف المخزون الزائد</p>
        </div>

        <div className="bg-gradient-to-br from-purple-500 to-purple-600 rounded-2xl p-6 text-white shadow-xl">
          <div className="flex items-center gap-3 mb-4">
            <div className="p-3 bg-white bg-opacity-20 rounded-xl">
              <Package className="w-6 h-6" />
            </div>
            <div>
              <div className="text-sm opacity-90">تنبيهات نشطة</div>
              <div className="text-3xl font-bold">١٢</div>
            </div>
          </div>
          <p className="text-sm opacity-90">توصيات بطلبات تجديد مبنية على التنبؤ</p>
        </div>
      </div>

      {/* Demand Forecast Chart */}
      <div className="bg-white rounded-2xl p-6 shadow-lg">
        <h3 className="text-gray-900 mb-4">توقعات الطلب الإجمالي - ٨ أسابيع</h3>
        <ResponsiveContainer width="100%" height={350}>
          <AreaChart data={forecastData}>
            <CartesianGrid strokeDasharray="3 3" stroke="#e5e7eb" />
            <XAxis dataKey="week" stroke="#6b7280" />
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
            <Area
              type="monotone"
              dataKey="lower"
              stroke="none"
              fill="#dbeafe"
              fillOpacity={0.3}
              name="الحد الأدنى"
            />
            <Area
              type="monotone"
              dataKey="upper"
              stroke="none"
              fill="#dbeafe"
              fillOpacity={0.3}
              name="الحد الأقصى"
            />
            <Area
              type="monotone"
              dataKey="actual"
              stroke="#3b82f6"
              fill="#3b82f6"
              fillOpacity={0.6}
              name="المبيعات الفعلية"
              strokeWidth={2}
            />
            <Area
              type="monotone"
              dataKey="predicted"
              stroke="#8b5cf6"
              fill="#8b5cf6"
              fillOpacity={0.4}
              strokeDasharray="5 5"
              name="التنبؤ"
              strokeWidth={2}
            />
          </AreaChart>
        </ResponsiveContainer>
        <div className="mt-4 flex items-center gap-4 text-sm text-gray-600 justify-center">
          <div className="flex items-center gap-2">
            <div className="w-4 h-0.5 bg-blue-600"></div>
            <span>البيانات الفعلية</span>
          </div>
          <div className="flex items-center gap-2">
            <div className="w-4 h-0.5 bg-purple-600" style={{ borderTop: '2px dashed' }}></div>
            <span>التنبؤ بالطلب</span>
          </div>
          <div className="flex items-center gap-2">
            <div className="w-4 h-4 bg-blue-100 rounded"></div>
            <span>نطاق التنبؤ (±)</span>
          </div>
        </div>
      </div>

      {/* Seasonal Patterns */}
      <div className="bg-white rounded-2xl p-6 shadow-lg">
        <h3 className="text-gray-900 mb-4">الأنماط الموسمية - حسب فئة الدواء</h3>
        <ResponsiveContainer width="100%" height={300}>
          <BarChart data={seasonalPatterns}>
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
            <Bar dataKey="أدوية البرد" fill="#3b82f6" radius={[8, 8, 0, 0]} />
            <Bar dataKey="فيتامينات" fill="#10b981" radius={[8, 8, 0, 0]} />
            <Bar dataKey="أدوية مزمنة" fill="#8b5cf6" radius={[8, 8, 0, 0]} />
          </BarChart>
        </ResponsiveContainer>
      </div>

      {/* Medicine-Specific Forecasts */}
      <div className="bg-white rounded-2xl shadow-lg overflow-hidden">
        <div className="p-6 border-b border-gray-200">
          <h3 className="text-gray-900">توصيات التجديد المبنية على التنبؤ</h3>
        </div>
        <div className="overflow-x-auto">
          <table className="w-full">
            <thead className="bg-gray-50">
              <tr>
                <th className="px-6 py-3 text-right text-gray-700">الدواء</th>
                <th className="px-6 py-3 text-right text-gray-700">المخزون الحالي</th>
                <th className="px-6 py-3 text-right text-gray-700">متوسط المبيعات</th>
                <th className="px-6 py-3 text-right text-gray-700">الطلب المتوقع</th>
                <th className="px-6 py-3 text-right text-gray-700">الكمية الموصى بها</th>
                <th className="px-6 py-3 text-right text-gray-700">الثقة</th>
                <th className="px-6 py-3 text-right text-gray-700">الأولوية</th>
                <th className="px-6 py-3 text-right text-gray-700">السبب</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-gray-200">
              {medicineForecast.map((item, index) => (
                <tr key={index} className="hover:bg-gray-50 transition-colors">
                  <td className="px-6 py-4">
                    <div className="font-medium text-gray-900">{item.name}</div>
                  </td>
                  <td className="px-6 py-4">
                    <span className={`font-medium ${
                      item.currentStock < item.avgWeeklySales * 2 ? 'text-red-600' : 'text-gray-900'
                    }`}>
                      {item.currentStock}
                    </span>
                  </td>
                  <td className="px-6 py-4 text-gray-600">{item.avgWeeklySales} / أسبوع</td>
                  <td className="px-6 py-4">
                    <div className="flex items-center gap-2">
                      <span className="font-medium text-blue-600">{item.predictedDemand}</span>
                      {item.trend === 'up' && <TrendingUp className="w-4 h-4 text-green-600" />}
                      {item.trend === 'down' && <TrendingUp className="w-4 h-4 text-red-600 rotate-180" />}
                    </div>
                  </td>
                  <td className="px-6 py-4">
                    <span className="font-bold text-purple-600">{item.recommendedOrder}</span>
                  </td>
                  <td className="px-6 py-4">
                    <div className="flex items-center gap-2">
                      <div className="flex-1 max-w-[60px] h-2 bg-gray-200 rounded-full overflow-hidden">
                        <div
                          className={`h-full rounded-full ${
                            item.confidence >= 90 ? 'bg-green-500' :
                            item.confidence >= 80 ? 'bg-blue-500' : 'bg-yellow-500'
                          }`}
                          style={{ width: `${item.confidence}%` }}
                        ></div>
                      </div>
                      <span className="text-sm text-gray-600">{item.confidence}%</span>
                    </div>
                  </td>
                  <td className="px-6 py-4">
                    <span className={`inline-flex px-3 py-1 rounded-full text-xs ${
                      item.priority === 'عالي' ? 'bg-red-100 text-red-800' :
                      item.priority === 'متوسط' ? 'bg-yellow-100 text-yellow-800' :
                      'bg-gray-100 text-gray-800'
                    }`}>
                      {item.priority}
                    </span>
                  </td>
                  <td className="px-6 py-4">
                    <div className="text-sm text-gray-600 max-w-xs">{item.reason}</div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>

      {/* Action Buttons */}
      <div className="flex gap-4">
        <button className="flex-1 flex items-center justify-center gap-2 px-6 py-3 bg-gradient-to-r from-purple-600 to-blue-600 text-white rounded-xl hover:from-purple-700 hover:to-blue-700 transition-colors shadow-lg">
          <Brain className="w-5 h-5" />
          <span>إنشاء طلبات تلقائية من التوصيات</span>
        </button>
        <button className="flex items-center justify-center gap-2 px-6 py-3 bg-white text-gray-700 border border-gray-300 rounded-xl hover:bg-gray-50 transition-colors">
          <Calendar className="w-5 h-5" />
          <span>جدولة مراجعة دورية</span>
        </button>
      </div>
    </div>
  );
}
