import { useState } from 'react';
import { PackageCheck, AlertTriangle, CheckCircle, XCircle, Upload, Thermometer, Calendar } from 'lucide-react';

export function GoodsReceipt() {
  const [selectedReceipt, setSelectedReceipt] = useState<any>(null);
  const [showInspectionModal, setShowInspectionModal] = useState(false);

  const receipts = [
    {
      id: 'GR-6001',
      poId: 'PO-4002',
      supplier: 'شركة النهضة للأدوية',
      arrivalDate: '٢٠٢٥-١١-١٧ ٠٩:١٥ ص',
      items: [
        {
          name: 'إنسولين لانتوس',
          ordered: 200,
          received: 200,
          batch: 'BT-2503',
          lotNumber: 'LOT-45678',
          expiry: '٢٠٢٦-١١-٣٠',
          packaging: 'سليم',
          temperature: '٤°م',
          tempCompliance: true,
          status: 'pending'
        },
        {
          name: 'جلوكوفاج أقراص',
          ordered: 800,
          received: 800,
          batch: 'BT-2504',
          lotNumber: 'LOT-45679',
          expiry: '٢٠٢٦-٠٩-١٥',
          packaging: 'سليم',
          temperature: '٢٢°م',
          tempCompliance: true,
          status: 'pending'
        },
      ],
      status: 'inspection_pending',
      statusText: 'في انتظار الفحص',
      warehouse: 'مستودع العقدة الشرقية',
      complianceOfficer: 'كريم محمود',
      warehouseClerk: 'أحمد حسن',
      totalValue: 115200
    },
    {
      id: 'GR-6002',
      poId: 'PO-4003',
      supplier: 'الشركة المصرية للتجارة الدوائية',
      arrivalDate: '٢٠٢٥-١١-١٥ ٠٩:٣٠ ص',
      items: [
        {
          name: 'كونجستال أقراص',
          ordered: 1500,
          received: 1500,
          batch: 'BT-2505',
          lotNumber: 'LOT-45680',
          expiry: '٢٠٢٦-٠٨-٢٠',
          packaging: 'سليم',
          temperature: '٢٠°م',
          tempCompliance: true,
          status: 'approved'
        },
        {
          name: 'نيوروبيون حقن',
          ordered: 400,
          received: 400,
          batch: 'BT-2506',
          lotNumber: 'LOT-45681',
          expiry: '٢٠٢٦-٠٧-١٠',
          packaging: 'سليم',
          temperature: '٦°م',
          tempCompliance: true,
          status: 'approved'
        },
        {
          name: 'فيتامين سي أقراص',
          ordered: 1000,
          received: 1000,
          batch: 'BT-2507',
          lotNumber: 'LOT-45682',
          expiry: '٢٠٢٦-١٠-٠٥',
          packaging: 'سليم',
          temperature: '٢١°م',
          tempCompliance: true,
          status: 'approved'
        },
      ],
      status: 'approved',
      statusText: 'تمت الموافقة',
      inspectionDate: '٢٠٢٥-١١-١٥ ١٠:٤٥ ص',
      approvalDate: '٢٠٢٥-١١-١٥ ١١:٣٠ ص',
      warehouse: 'مستودع العقدة الغربية',
      complianceOfficer: 'كريم محمود',
      warehouseClerk: 'محمد صلاح',
      procurementOfficer: 'سارة حسن',
      totalValue: 97776,
      invoiceUploaded: true,
      invoiceNumber: 'INV-٨٨٨٨',
      paymentCreated: true
    },
    {
      id: 'GR-6003',
      poId: 'PO-4005',
      supplier: 'مجموعة الدلتا الطبية',
      arrivalDate: '٢٠٢٥-١١-١٤ ٠٢:٣٠ م',
      items: [
        {
          name: 'أموكسيسيلين كبسولات',
          ordered: 500,
          received: 480,
          batch: 'BT-2509',
          lotNumber: 'LOT-45683',
          expiry: '٢٠٢٦-٠٣-١٥',
          packaging: 'تلف في ٢٠ عبوة',
          temperature: '٢٥°م',
          tempCompliance: false,
          status: 'rejected',
          rejectionReason: 'تجاوز درجة الحرارة الموصى بها (١٥-٢٥°م) + تلف في التعبئة'
        },
      ],
      status: 'rejected',
      statusText: 'مرفوض',
      inspectionDate: '٢٠٢٥-١١-١٤ ٠٣:٠٠ م',
      rejectionDate: '٢٠٢٥-١١-١٤ ٠٣:٤٥ م',
      warehouse: 'مستودع العقدة الشمالية',
      complianceOfficer: 'كريم محمود',
      warehouseClerk: 'أحمد حسن',
      procurementOfficer: 'أحمد فاروق',
      totalValue: 36000,
      actionTaken: 'حجر صحي - في انتظار قرار الإرجاع'
    },
  ];

  const getStatusColor = (status: string) => {
    switch (status) {
      case 'inspection_pending': return 'bg-yellow-100 text-yellow-800 border-yellow-200';
      case 'approved': return 'bg-green-100 text-green-800 border-green-200';
      case 'rejected': return 'bg-red-100 text-red-800 border-red-200';
      default: return 'bg-gray-100 text-gray-800 border-gray-200';
    }
  };

  const getItemStatusColor = (status: string) => {
    switch (status) {
      case 'pending': return 'bg-yellow-100 text-yellow-800';
      case 'approved': return 'bg-green-100 text-green-800';
      case 'rejected': return 'bg-red-100 text-red-800';
      default: return 'bg-gray-100 text-gray-800';
    }
  };

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-gray-900 mb-2">استلام وفحص البضائع</h1>
        <p className="text-gray-600">فحص والتحقق من مطابقة الشحنات للمواصفات</p>
      </div>

      {/* Info Banner */}
      <div className="bg-gradient-to-r from-cyan-50 to-blue-50 border border-cyan-200 rounded-xl p-4">
        <div className="flex items-start gap-3">
          <PackageCheck className="w-5 h-5 text-cyan-600 flex-shrink-0 mt-0.5" />
          <div>
            <p className="text-cyan-900 font-medium mb-1">عملية الفحص والتحقق</p>
            <div className="text-cyan-700 text-sm space-y-1">
              <p>١. <strong>الفحص الأولي:</strong> مسؤول الامتثال يتحقق من أرقام الدفعات، تواريخ الصلاحية، سلامة التعبئة، ودرجات الحرارة</p>
              <p>٢. <strong>المطابقة:</strong> موظف المستودع يؤكد استلام الكمية وتطابقها مع أمر الشراء</p>
              <p>٣. <strong>التحقق المالي:</strong> مسؤول المشتريات يتحقق من الفاتورة ومطابقتها للطلب</p>
              <p>٤. <strong>القرار:</strong> الموافقة (إضافة للمخزون) أو الرفض (حجر صحي / إرجاع)</p>
            </div>
          </div>
        </div>
      </div>

      {/* Progress Tracker */}
      <div className="bg-white rounded-xl p-6 shadow-lg">
        <h3 className="text-gray-900 mb-4">مراحل عملية الاستلام</h3>
        <div className="flex items-center justify-between">
          <div className="flex-1">
            <div className="flex items-center gap-2 mb-2">
              <div className="w-8 h-8 bg-green-500 rounded-full flex items-center justify-center">
                <CheckCircle className="w-5 h-5 text-white" />
              </div>
              <span className="text-sm font-medium text-gray-900">وصول الشحنة</span>
            </div>
            <div className="text-xs text-gray-600 mr-10">تسجيل وصول البضائع</div>
          </div>
          <div className="h-0.5 flex-1 bg-green-500"></div>
          <div className="flex-1">
            <div className="flex items-center gap-2 mb-2">
              <div className="w-8 h-8 bg-blue-500 rounded-full flex items-center justify-center">
                <AlertTriangle className="w-5 h-5 text-white" />
              </div>
              <span className="text-sm font-medium text-gray-900">فحص الامتثال</span>
            </div>
            <div className="text-xs text-gray-600 mr-10">التحقق من المواصفات</div>
          </div>
          <div className="h-0.5 flex-1 bg-gray-300"></div>
          <div className="flex-1">
            <div className="flex items-center gap-2 mb-2">
              <div className="w-8 h-8 bg-gray-300 rounded-full flex items-center justify-center">
                <PackageCheck className="w-5 h-5 text-white" />
              </div>
              <span className="text-sm font-medium text-gray-900">تأكيد الكمية</span>
            </div>
            <div className="text-xs text-gray-600 mr-10">مطابقة مع الطلب</div>
          </div>
          <div className="h-0.5 flex-1 bg-gray-300"></div>
          <div className="flex-1">
            <div className="flex items-center gap-2 mb-2">
              <div className="w-8 h-8 bg-gray-300 rounded-full flex items-center justify-center">
                <CheckCircle className="w-5 h-5 text-white" />
              </div>
              <span className="text-sm font-medium text-gray-900">إضافة للمخزون</span>
            </div>
            <div className="text-xs text-gray-600 mr-10">تحديث الأرصدة</div>
          </div>
        </div>
      </div>

      {/* Receipts List */}
      <div className="space-y-4">
        {receipts.map((receipt) => (
          <div key={receipt.id} className="bg-white rounded-xl shadow-lg hover:shadow-xl transition-all overflow-hidden border border-gray-200">
            <div className="p-6">
              {/* Header */}
              <div className="flex items-start justify-between mb-4">
                <div>
                  <div className="flex items-center gap-3 mb-2">
                    <span className="font-bold text-gray-900 text-lg">{receipt.id}</span>
                    <span className={`inline-flex px-3 py-1 rounded-full text-xs border ${getStatusColor(receipt.status)}`}>
                      {receipt.statusText}
                    </span>
                  </div>
                  <div className="text-sm text-gray-600 space-y-1">
                    <div>أمر الشراء: <span className="font-medium text-gray-900">{receipt.poId}</span></div>
                    <div>المورد: <span className="font-medium text-gray-900">{receipt.supplier}</span></div>
                    <div>المستودع: <span className="font-medium text-gray-900">{receipt.warehouse}</span></div>
                  </div>
                </div>
                <div className="text-left">
                  <div className="text-sm text-gray-600 mb-1">القيمة الإجمالية</div>
                  <div className="text-2xl font-bold text-blue-600">{receipt.totalValue.toLocaleString()} ج.م</div>
                </div>
              </div>

              {/* Items Table */}
              <div className="mb-4 border border-gray-200 rounded-xl overflow-hidden">
                <table className="w-full">
                  <thead className="bg-gray-50">
                    <tr>
                      <th className="px-3 py-2 text-right text-xs text-gray-700">الصنف</th>
                      <th className="px-3 py-2 text-right text-xs text-gray-700">المطلوب</th>
                      <th className="px-3 py-2 text-right text-xs text-gray-700">المستلم</th>
                      <th className="px-3 py-2 text-right text-xs text-gray-700">الدفعة</th>
                      <th className="px-3 py-2 text-right text-xs text-gray-700">الصلاحية</th>
                      <th className="px-3 py-2 text-right text-xs text-gray-700">الحالة</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-gray-200">
                    {receipt.items.map((item, index) => (
                      <tr key={index} className="hover:bg-gray-50">
                        <td className="px-3 py-2 text-sm font-medium text-gray-900">{item.name}</td>
                        <td className="px-3 py-2 text-sm text-gray-600">{item.ordered}</td>
                        <td className="px-3 py-2 text-sm">
                          <span className={item.ordered !== item.received ? 'text-red-600 font-medium' : 'text-gray-600'}>
                            {item.received}
                          </span>
                        </td>
                        <td className="px-3 py-2 text-sm text-gray-600">{item.batch}</td>
                        <td className="px-3 py-2 text-sm text-gray-600">{item.expiry}</td>
                        <td className="px-3 py-2">
                          <span className={`inline-flex px-2 py-1 rounded-full text-xs ${getItemStatusColor(item.status)}`}>
                            {item.status === 'pending' ? 'معلق' : item.status === 'approved' ? 'موافق' : 'مرفوض'}
                          </span>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>

              {/* Inspection Details */}
              {receipt.status === 'approved' && (
                <div className="bg-green-50 border border-green-200 rounded-lg p-4 mb-4">
                  <div className="flex items-start gap-2">
                    <CheckCircle className="w-5 h-5 text-green-600 flex-shrink-0 mt-0.5" />
                    <div className="flex-1">
                      <div className="font-medium text-green-900 mb-2">تمت الموافقة على الشحنة</div>
                      <div className="grid grid-cols-2 gap-2 text-sm">
                        <div className="text-green-700">تاريخ الفحص: {receipt.inspectionDate}</div>
                        <div className="text-green-700">تاريخ الموافقة: {receipt.approvalDate}</div>
                        <div className="text-green-700">مسؤول الامتثال: {receipt.complianceOfficer}</div>
                        <div className="text-green-700">موظف المستودع: {receipt.warehouseClerk}</div>
                      </div>
                      {receipt.invoiceUploaded && (
                        <div className="mt-2 flex items-center gap-4 text-xs text-green-600">
                          <div className="flex items-center gap-1">
                            <CheckCircle className="w-3 h-3" />
                            <span>تم رفع الفاتورة: {receipt.invoiceNumber}</span>
                          </div>
                          {receipt.paymentCreated && (
                            <div className="flex items-center gap-1">
                              <CheckCircle className="w-3 h-3" />
                              <span>تم إنشاء سند الدفع</span>
                            </div>
                          )}
                        </div>
                      )}
                    </div>
                  </div>
                </div>
              )}

              {receipt.status === 'rejected' && (
                <div className="bg-red-50 border border-red-200 rounded-lg p-4 mb-4">
                  <div className="flex items-start gap-2">
                    <XCircle className="w-5 h-5 text-red-600 flex-shrink-0 mt-0.5" />
                    <div className="flex-1">
                      <div className="font-medium text-red-900 mb-2">تم رفض الشحنة</div>
                      {receipt.items.filter((i: any) => i.status === 'rejected').map((item: any, idx: number) => (
                        <div key={idx} className="mb-2">
                          <div className="text-sm font-medium text-red-800">{item.name}:</div>
                          <div className="text-sm text-red-700">{item.rejectionReason}</div>
                        </div>
                      ))}
                      <div className="mt-3 pt-3 border-t border-red-200 text-sm text-red-700">
                        الإجراء المتخذ: <span className="font-medium">{receipt.actionTaken}</span>
                      </div>
                    </div>
                  </div>
                </div>
              )}

              {/* Actions */}
              <div className="flex gap-2">
                <button
                  onClick={() => setSelectedReceipt(receipt)}
                  className="flex-1 px-4 py-2 bg-blue-600 text-white rounded-lg hover:bg-blue-700 transition-colors"
                >
                  عرض التفاصيل الكاملة
                </button>
                {receipt.status === 'inspection_pending' && (
                  <>
                    <button
                      onClick={() => {
                        setSelectedReceipt(receipt);
                        setShowInspectionModal(true);
                      }}
                      className="px-4 py-2 bg-green-600 text-white rounded-lg hover:bg-green-700 transition-colors"
                    >
                      بدء الفحص
                    </button>
                    <button className="px-4 py-2 bg-red-600 text-white rounded-lg hover:bg-red-700 transition-colors">
                      رفض
                    </button>
                  </>
                )}
                {receipt.status === 'approved' && !receipt.paymentCreated && (
                  <button className="px-4 py-2 bg-purple-600 text-white rounded-lg hover:bg-purple-700 transition-colors flex items-center gap-2">
                    <Upload className="w-4 h-4" />
                    <span>رفع الفاتورة</span>
                  </button>
                )}
              </div>
            </div>
          </div>
        ))}
      </div>

      {/* Inspection Modal */}
      {showInspectionModal && selectedReceipt && (
        <div className="fixed inset-0 bg-black bg-opacity-50 flex items-center justify-center z-50 p-4">
          <div className="bg-white rounded-2xl max-w-4xl w-full max-h-[90vh] overflow-y-auto">
            <div className="sticky top-0 bg-white border-b border-gray-200 p-6">
              <div className="flex items-center justify-between">
                <div>
                  <h2 className="text-gray-900 mb-1">نموذج فحص الشحنة</h2>
                  <p className="text-gray-600">{selectedReceipt.id}</p>
                </div>
                <button
                  onClick={() => {
                    setShowInspectionModal(false);
                    setSelectedReceipt(null);
                  }}
                  className="text-gray-500 hover:text-gray-700 text-2xl"
                >
                  ×
                </button>
              </div>
            </div>

            <div className="p-6 space-y-4">
              {selectedReceipt.items.map((item: any, index: number) => (
                <div key={index} className="border border-gray-200 rounded-xl p-4">
                  <div className="font-medium text-gray-900 mb-3">{item.name}</div>
                  <div className="grid grid-cols-2 gap-4">
                    <div className="bg-gray-50 rounded-lg p-3">
                      <div className="text-xs text-gray-600 mb-1">رقم الدفعة</div>
                      <div className="font-medium text-gray-900">{item.batch}</div>
                    </div>
                    <div className="bg-gray-50 rounded-lg p-3">
                      <div className="text-xs text-gray-600 mb-1">رقم اللوط</div>
                      <div className="font-medium text-gray-900">{item.lotNumber}</div>
                    </div>
                    <div className="bg-gray-50 rounded-lg p-3">
                      <div className="text-xs text-gray-600 mb-1 flex items-center gap-1">
                        <Calendar className="w-3 h-3" />
                        تاريخ الصلاحية
                      </div>
                      <div className="font-medium text-gray-900">{item.expiry}</div>
                    </div>
                    <div className="bg-gray-50 rounded-lg p-3">
                      <div className="text-xs text-gray-600 mb-1 flex items-center gap-1">
                        <Thermometer className="w-3 h-3" />
                        درجة الحرارة
                      </div>
                      <div className={`font-medium ${item.tempCompliance ? 'text-green-600' : 'text-red-600'}`}>
                        {item.temperature}
                      </div>
                    </div>
                    <div className="col-span-2 bg-gray-50 rounded-lg p-3">
                      <div className="text-xs text-gray-600 mb-1">حالة التعبئة</div>
                      <div className="font-medium text-gray-900">{item.packaging}</div>
                    </div>
                  </div>
                  <div className="mt-3 flex gap-2">
                    <button className="flex-1 px-4 py-2 bg-green-600 text-white rounded-lg hover:bg-green-700">
                      موافق
                    </button>
                    <button className="flex-1 px-4 py-2 bg-red-600 text-white rounded-lg hover:bg-red-700">
                      رفض
                    </button>
                  </div>
                </div>
              ))}

              <div className="pt-4 border-t border-gray-200">
                <button className="w-full px-6 py-3 bg-blue-600 text-white rounded-xl hover:bg-blue-700 transition-colors">
                  حفظ نتائج الفحص
                </button>
              </div>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
