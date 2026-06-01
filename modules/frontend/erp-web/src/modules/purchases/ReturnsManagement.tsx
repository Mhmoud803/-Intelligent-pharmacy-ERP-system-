import { useState } from 'react';
import { AlertTriangle, Search, Filter, RotateCcw, CheckCircle, Clock, FileText, Upload } from 'lucide-react';

export function ReturnsManagement() {
  const [selectedReturn, setSelectedReturn] = useState<any>(null);
  const [showCreateModal, setShowCreateModal] = useState(false);
  const [filterStatus, setFilterStatus] = useState('all');

  const returns = [
    {
      id: 'RET-7001',
      poId: 'PO-4005',
      grId: 'GR-6003',
      supplier: 'مجموعة الدلتا الطبية',
      items: [
        {
          name: 'أموكسيسيلين كبسولات',
          quantity: 20,
          batch: 'BT-2509',
          reason: 'تلف في التعبئة',
          value: 1440
        },
      ],
      totalValue: 1440,
      status: 'requested',
      statusText: 'تم الطلب',
      requestDate: '٢٠٢٥-١١-١٤ ٠٤:٠٠ م',
      reason: 'تلف في التعبئة + عدم مطابقة درجة الحرارة',
      requestedBy: 'أحمد فاروق',
      warehouse: 'مستودع العقدة الشمالية',
      documentsUploaded: ['تقرير الفحص', 'صور التلف']
    },
    {
      id: 'RET-7002',
      poId: 'PO-4006',
      grId: 'GR-6004',
      supplier: 'شركة النهضة للأدوية',
      items: [
        {
          name: 'كونجستال أقراص',
          quantity: 50,
          batch: 'BT-2510',
          reason: 'كمية زائدة - خطأ في التسليم',
          value: 2350
        },
      ],
      totalValue: 2350,
      status: 'approved',
      statusText: 'موافقة المورد',
      requestDate: '٢٠٢٥-١١-١٣ ٠٩:٠٠ ص',
      approvalDate: '٢٠٢٥-١١-١٣ ٠٢:٣٠ م',
      reason: 'كمية زائدة عن المطلوب',
      requestedBy: 'محمد السيد',
      approvedBy: 'مدير المشتريات - شركة النهضة',
      warehouse: 'مستودع العقدة الشرقية',
      returnInstructions: 'سيتم الاستلام خلال ٣ أيام عمل',
      documentsUploaded: ['مستند الإرجاع', 'صورة من الفاتورة']
    },
    {
      id: 'RET-7003',
      poId: 'PO-4007',
      grId: 'GR-6005',
      supplier: 'الشركة المصرية للتجارة الدوائية',
      items: [
        {
          name: 'جلوكوفاج أقراص',
          quantity: 100,
          batch: 'BT-2511',
          reason: 'صلاحية قريبة - أقل من ٦ شهور',
          value: 5500
        },
      ],
      totalValue: 5500,
      status: 'shipped',
      statusText: 'تم الشحن',
      requestDate: '٢٠٢٥-١١-١٢ ١٠:٠٠ ص',
      approvalDate: '٢٠٢٥-١١-١٢ ٠٣:٠٠ م',
      shippedDate: '٢٠٢٥-١١-١�� ٠٩:٣٠ ص',
      reason: 'تاريخ صلاحية لا يتوافق مع السياسة',
      requestedBy: 'سارة حسن',
      approvedBy: 'مدير المشتريات - الشركة المصرية',
      warehouse: 'مستودع العقدة الغربية',
      trackingNumber: 'RTN-٧٧٧٧',
      carrier: 'شركة الشحن السريع',
      estimatedDelivery: '٢٠٢٥-١١-١٦',
      documentsUploaded: ['إذن الإرجاع', 'بوليصة الشحن']
    },
    {
      id: 'RET-7004',
      poId: 'PO-4008',
      grId: 'GR-6006',
      supplier: 'مجموعة الدلتا الطبية',
      items: [
        {
          name: 'فيتامين د كبسولات',
          quantity: 200,
          batch: 'BT-2512',
          reason: 'خطأ في الصنف المطلوب',
          value: 5600
        },
      ],
      totalValue: 5600,
      status: 'completed',
      statusText: 'مكتمل',
      requestDate: '٢٠٢٥-١١-١٠ ٠٨:٠٠ ص',
      approvalDate: '٢٠٢٥-١١-١٠ ١١:٠٠ ص',
      shippedDate: '٢٠٢٥-١١-١١ ١٠:٠٠ ص',
      completedDate: '٢٠٢٥-١١-١٣ ٠٢:٠٠ م',
      reason: 'تم تسليم صنف مختلف عن المطلوب',
      requestedBy: 'أحمد فاروق',
      approvedBy: 'مدير المشتريات - مجموعة الدلتا',
      warehouse: 'مستودع العقدة الشمالية',
      refundStatus: 'تم الاسترداد',
      refundAmount: 5600,
      refundDate: '٢٠٢٥-١١-١٣',
      documentsUploaded: ['إشعار الاستلام من المورد', 'إشعار الاسترداد']
    },
  ];

  const getStatusColor = (status: string) => {
    switch (status) {
      case 'requested': return 'bg-yellow-100 text-yellow-800 border-yellow-200';
      case 'approved': return 'bg-blue-100 text-blue-800 border-blue-200';
      case 'shipped': return 'bg-purple-100 text-purple-800 border-purple-200';
      case 'completed': return 'bg-green-100 text-green-800 border-green-200';
      case 'rejected': return 'bg-red-100 text-red-800 border-red-200';
      default: return 'bg-gray-100 text-gray-800 border-gray-200';
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-gray-900 mb-2">إدارة المرتجعات</h1>
          <p className="text-gray-600">إدارة مرتجعات البضائع للموردين</p>
        </div>
        <button
          onClick={() => setShowCreateModal(true)}
          className="flex items-center gap-2 px-4 py-2 bg-blue-600 text-white rounded-lg hover:bg-blue-700 transition-colors shadow-lg"
        >
          <RotateCcw className="w-5 h-5" />
          <span>طلب إر��اع جديد</span>
        </button>
      </div>

      {/* Info Banner */}
      <div className="bg-gradient-to-r from-orange-50 to-red-50 border border-orange-200 rounded-xl p-4">
        <div className="flex items-start gap-3">
          <RotateCcw className="w-5 h-5 text-orange-600 flex-shrink-0 mt-0.5" />
          <div>
            <p className="text-orange-900 font-medium mb-1">عملية الإرجاع</p>
            <div className="text-orange-700 text-sm space-y-1">
              <p>١. <strong>تحديد الطلب:</strong> مسؤول المشتريات يحدد أمر الشراء المطلوب إرجاعه</p>
              <p>٢. <strong>إنشاء طلب الإرجاع:</strong> تحديد الأصناف والأسباب ورفع المستندات</p>
              <p>٣. <strong>موافقة المورد:</strong> في انتظار موافقة المورد على الإرجاع</p>
              <p>٤. <strong>تنفيذ الإرجاع:</strong> شحن البضائع للمورد وتتبع الشحنة</p>
              <p>٥. <strong>الإغلاق:</strong> استلام المورد وإصدار إشعار الاسترداد</p>
            </div>
          </div>
        </div>
      </div>

      {/* Return Flow Bar */}
      <div className="bg-white rounded-xl p-6 shadow-lg">
        <h3 className="text-gray-900 mb-4">مراحل عملي�� الإرجاع</h3>
        <div className="flex items-center justify-between">
          <div className="flex-1 text-center">
            <div className="w-10 h-10 bg-blue-600 rounded-full flex items-center justify-center mx-auto mb-2">
              <FileText className="w-5 h-5 text-white" />
            </div>
            <div className="text-sm font-medium text-gray-900">طلب الإرجاع</div>
          </div>
          <div className="h-0.5 flex-1 bg-gray-300"></div>
          <div className="flex-1 text-center">
            <div className="w-10 h-10 bg-yellow-500 rounded-full flex items-center justify-center mx-auto mb-2">
              <Clock className="w-5 h-5 text-white" />
            </div>
            <div className="text-sm font-medium text-gray-900">موافقة المورد</div>
          </div>
          <div className="h-0.5 flex-1 bg-gray-300"></div>
          <div className="flex-1 text-center">
            <div className="w-10 h-10 bg-purple-500 rounded-full flex items-center justify-center mx-auto mb-2">
              <RotateCcw className="w-5 h-5 text-white" />
            </div>
            <div className="text-sm font-medium text-gray-900">الشحن</div>
          </div>
          <div className="h-0.5 flex-1 bg-gray-300"></div>
          <div className="flex-1 text-center">
            <div className="w-10 h-10 bg-green-500 rounded-full flex items-center justify-center mx-auto mb-2">
              <CheckCircle className="w-5 h-5 text-white" />
            </div>
            <div className="text-sm font-medium text-gray-900">مكتمل</div>
          </div>
        </div>
      </div>

      {/* Returns List */}
      <div className="space-y-4">
        {returns.map((returnItem) => (
          <div key={returnItem.id} className="bg-white rounded-xl shadow-lg hover:shadow-xl transition-all overflow-hidden border border-gray-200">
            <div className="p-6">
              {/* Header */}
              <div className="flex items-start justify-between mb-4">
                <div>
                  <div className="flex items-center gap-3 mb-2">
                    <span className="font-bold text-gray-900 text-lg">{returnItem.id}</span>
                    <span className={`inline-flex px-3 py-1 rounded-full text-xs border ${getStatusColor(returnItem.status)}`}>
                      {returnItem.statusText}
                    </span>
                  </div>
                  <div className="text-sm text-gray-600 space-y-1">
                    <div>المورد: <span className="font-medium text-gray-900">{returnItem.supplier}</span></div>
                    <div>أمر الشراء: <span className="font-medium text-gray-900">{returnItem.poId}</span></div>
                    <div>المستودع: <span className="font-medium text-gray-900">{returnItem.warehouse}</span></div>
                  </div>
                </div>
                <div className="text-left">
                  <div className="text-sm text-gray-600 mb-1">قيمة الإرجاع</div>
                  <div className="text-2xl font-bold text-red-600">{returnItem.totalValue.toLocaleString()} ج.م</div>
                </div>
              </div>

              {/* Items */}
              <div className="bg-gray-50 rounded-lg p-4 mb-4">
                <div className="font-medium text-gray-900 mb-2">الأصناف المرتجعة:</div>
                {returnItem.items.map((item, index) => (
                  <div key={index} className="flex items-start justify-between text-sm mb-2 last:mb-0">
                    <div className="flex-1">
                      <div className="text-gray-900 font-medium">{item.name}</div>
                      <div className="text-gray-600 text-xs">الك��ية: {item.quantity} • الدفعة: {item.batch}</div>
                      <div className="text-red-600 text-xs mt-1">السبب: {item.reason}</div>
                    </div>
                    <div className="font-medium text-gray-900">{item.value.toLocaleString()} ج.م</div>
                  </div>
                ))}
              </div>

              {/* Reason */}
              <div className="bg-amber-50 border border-amber-200 rounded-lg p-3 mb-4">
                <div className="text-xs text-amber-700 mb-1 font-medium">سبب الإرجاع:</div>
                <div className="text-sm text-amber-900">{returnItem.reason}</div>
              </div>

              {/* Timeline */}
              <div className="grid grid-cols-2 md:grid-cols-4 gap-3 mb-4">
                <div className="bg-gray-50 rounded-lg p-3">
                  <div className="text-xs text-gray-600 mb-1">تاريخ الطلب</div>
                  <div className="text-sm font-medium text-gray-900">{returnItem.requestDate}</div>
                </div>
                {returnItem.approvalDate && (
                  <div className="bg-blue-50 rounded-lg p-3">
                    <div className="text-xs text-blue-700 mb-1">تاريخ الموافقة</div>
                    <div className="text-sm font-medium text-blue-900">{returnItem.approvalDate}</div>
                  </div>
                )}
                {returnItem.shippedDate && (
                  <div className="bg-purple-50 rounded-lg p-3">
                    <div className="text-xs text-purple-700 mb-1">تاريخ الشحن</div>
                    <div className="text-sm font-medium text-purple-900">{returnItem.shippedDate}</div>
                  </div>
                )}
                {returnItem.completedDate && (
                  <div className="bg-green-50 rounded-lg p-3">
                    <div className="text-xs text-green-700 mb-1">تاريخ الإتمام</div>
                    <div className="text-sm font-medium text-green-900">{returnItem.completedDate}</div>
                  </div>
                )}
              </div>

              {/* Tracking Info */}
              {returnItem.status === 'shipped' && returnItem.trackingNumber && (
                <div className="bg-purple-50 border border-purple-200 rounded-lg p-3 mb-4">
                  <div className="flex items-center justify-between">
                    <div>
                      <div className="text-sm font-medium text-purple-900 mb-1">الشحنة في الطريق</div>
                      <div className="text-xs text-purple-700">رقم التتبع: {returnItem.trackingNumber}</div>
                      <div className="text-xs text-purple-700">شركة الشحن: {returnItem.carrier}</div>
                    </div>
                    <div className="text-left">
                      <div className="text-xs text-purple-700">الوصول المتوقع</div>
                      <div className="text-sm font-medium text-purple-900">{returnItem.estimatedDelivery}</div>
                    </div>
                  </div>
                </div>
              )}

              {/* Refund Info */}
              {returnItem.status === 'completed' && returnItem.refundStatus && (
                <div className="bg-green-50 border border-green-200 rounded-lg p-3 mb-4">
                  <div className="flex items-start gap-2">
                    <CheckCircle className="w-5 h-5 text-green-600 flex-shrink-0 mt-0.5" />
                    <div className="flex-1">
                      <div className="font-medium text-green-900 mb-1">تم الإرجاع بنجاح</div>
                      <div className="text-sm text-green-700">حالة الاسترداد: {returnItem.refundStatus}</div>
                      <div className="text-sm text-green-700">قيمة الاسترداد: {returnItem.refundAmount?.toLocaleString()} ج.م</div>
                      <div className="text-sm text-green-700">تاريخ الاسترداد: {returnItem.refundDate}</div>
                    </div>
                  </div>
                </div>
              )}

              {/* Documents */}
              {returnItem.documentsUploaded && returnItem.documentsUploaded.length > 0 && (
                <div className="mb-4">
                  <div className="text-xs text-gray-600 mb-2">المستندات المرفقة:</div>
                  <div className="flex flex-wrap gap-2">
                    {returnItem.documentsUploaded.map((doc, index) => (
                      <span key={index} className="inline-flex items-center gap-1 text-xs px-2 py-1 bg-gray-100 text-gray-700 rounded">
                        <FileText className="w-3 h-3" />
                        {doc}
                      </span>
                    ))}
                  </div>
                </div>
              )}

              {/* Actions */}
              <div className="flex gap-2">
                <button
                  onClick={() => setSelectedReturn(returnItem)}
                  className="flex-1 px-4 py-2 bg-blue-600 text-white rounded-lg hover:bg-blue-700 transition-colors"
                >
                  عرض التفاصيل الكاملة
                </button>
                {returnItem.status === 'requested' && (
                  <button className="px-4 py-2 bg-red-600 text-white rounded-lg hover:bg-red-700 transition-colors">
                    إلغاء الطلب
                  </button>
                )}
                {returnItem.status === 'approved' && (
                  <button className="px-4 py-2 bg-purple-600 text-white rounded-lg hover:bg-purple-700 transition-colors">
                    ترتيب الشحن
                  </button>
                )}
              </div>
            </div>
          </div>
        ))}
      </div>

      {/* Create Return Modal */}
      {showCreateModal && (
        <div className="fixed inset-0 bg-black bg-opacity-50 flex items-center justify-center z-50 p-4">
          <div className="bg-white rounded-2xl max-w-2xl w-full">
            <div className="border-b border-gray-200 p-6">
              <div className="flex items-center justify-between">
                <h2 className="text-gray-900">إنشاء طلب إرجاع جديد</h2>
                <button
                  onClick={() => setShowCreateModal(false)}
                  className="text-gray-500 hover:text-gray-700 text-2xl"
                >
                  ×
                </button>
              </div>
            </div>

            <div className="p-6 space-y-4">
              <div>
                <label className="block text-sm font-medium text-gray-700 mb-2">
                  اختر أمر الشراء
                </label>
                <select className="w-full px-4 py-2 border border-gray-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-blue-500">
                  <option>PO-4001 - مجموعة الدلتا الطبية</option>
                  <option>PO-4002 - شركة النهضة للأدوية</option>
                  <option>PO-4003 - الشركة المصرية للتجارة الدوائية</option>
                </select>
              </div>

              <div>
                <label className="block text-sm font-medium text-gray-700 mb-2">
                  سبب الإرجاع
                </label>
                <textarea
                  rows={3}
                  className="w-full px-4 py-2 border border-gray-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-blue-500"
                  placeholder="اكتب سبب الإرجاع..."
                ></textarea>
              </div>

              <div>
                <label className="block text-sm font-medium text-gray-700 mb-2">
                  رفع المستندات
                </label>
                <div className="border-2 border-dashed border-gray-300 rounded-lg p-6 text-center hover:border-blue-500 transition-colors cursor-pointer">
                  <Upload className="w-8 h-8 text-gray-400 mx-auto mb-2" />
                  <p className="text-sm text-gray-600">اضغط لرفع الملفات أو اسحبها هنا</p>
                  <p className="text-xs text-gray-500 mt-1">PDF, JPG, PNG (الحد الأقصى 10 ميجابايت)</p>
                </div>
              </div>

              <div className="pt-4 border-t border-gray-200 flex gap-3">
                <button className="flex-1 px-6 py-3 bg-blue-600 text-white rounded-xl hover:bg-blue-700 transition-colors">
                  إنشاء طلب الإرجاع
                </button>
                <button
                  onClick={() => setShowCreateModal(false)}
                  className="px-6 py-3 bg-gray-200 text-gray-700 rounded-xl hover:bg-gray-300 transition-colors"
                >
                  إلغاء
                </button>
              </div>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
