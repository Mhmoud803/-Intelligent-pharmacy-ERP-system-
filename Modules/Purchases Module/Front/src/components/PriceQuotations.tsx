import { useState, useEffect } from 'react';
import { FileText, TrendingDown, Star, Clock, CheckCircle, Send, Filter, Plus, X, Loader2, AlertCircle, ShoppingCart } from 'lucide-react';
import { rfqAPI, RFQ, supplierAPI, Supplier, RFQItemCreateRequest, SupplierQuotationResponse } from '../services/api';
import { toast } from 'sonner';

type NewRFQItemForm = {
  productId: number | '';
  qty: number | '';
};

interface NewRFQState {
  userId: number;
  supplierId?: number;
  items: NewRFQItemForm[];
}

const createEmptyItem = (): NewRFQItemForm => ({ productId: '', qty: '' });

export function PriceQuotations() {
  const [selectedQuotation, setSelectedQuotation] = useState<any>(null);
  const [filterStatus, setFilterStatus] = useState('all');
  const [showNewRFQModal, setShowNewRFQModal] = useState(false);
  const [rfqs, setRfqs] = useState<RFQ[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [suppliers, setSuppliers] = useState<Supplier[]>([]);
  const [suppliersLoading, setSuppliersLoading] = useState(false);
  const [rfqResponses, setRfqResponses] = useState<Record<number, SupplierQuotationResponse[]>>({});
  const [newRFQ, setNewRFQ] = useState<NewRFQState>({
    userId: 1, // Default user ID
    supplierId: undefined,
    items: [createEmptyItem()]
  });

  // Fetch RFQs from API
  useEffect(() => {
    fetchRFQs();
    fetchSuppliers();
  }, []);

  const fetchRFQs = async () => {
    try {
      setLoading(true);
      setError(null);
      const data = await rfqAPI.getAll();
      setRfqs(data);

      // Fetch responses for each RFQ from SupplierQuotation table
      const responsesMap: Record<number, SupplierQuotationResponse[]> = {};
      await Promise.all(
        data.map(async (rfq) => {
          try {
            const responses = await rfqAPI.getResponses(rfq.rfqId);
            if (responses.length > 0) {
              responsesMap[rfq.rfqId] = responses;
              console.log(`Found ${responses.length} responses for RFQ-${rfq.rfqId}`, responses);
            }
          } catch (err: any) {
            // RFQ might not have responses yet, ignore error
            console.debug(`No responses found for RFQ ${rfq.rfqId}:`, err?.error || err?.message);
          }
        })
      );
      console.log('Total RFQs with responses:', Object.keys(responsesMap).length);
      setRfqResponses(responsesMap);
    } catch (err: any) {
      setError(err?.error || "Failed to fetch RFQs");
      toast.error("Error loading RFQs");
      console.error("Error fetching RFQs:", err);
    } finally {
      setLoading(false);
    }
  };

  const fetchSuppliers = async () => {
    try {
      setSuppliersLoading(true);
      const data = await supplierAPI.getAll();
      setSuppliers(data);
    } catch (err: any) {
      toast.error(err?.error || "Failed to load suppliers");
      console.error("Error loading suppliers:", err);
    } finally {
      setSuppliersLoading(false);
    }
  };

  const handleCreateRFQ = async () => {
    if (!newRFQ.userId) {
      toast.error('يجب تحديد المستخدم المسؤول عن الطلب');
      return;
    }

    if (!newRFQ.supplierId) {
      toast.error('يرجى اختيار المورد الذي سيتم إرسال الطلب إليه');
      return;
    }

    const hasInvalidItems = newRFQ.items.some((item) => {
      const productId = Number(item.productId);
      const qty = Number(item.qty);
      return !productId || productId <= 0 || !qty || qty <= 0;
    });

    if (hasInvalidItems) {
      toast.error('يرجى إدخال معرّف المنتج والكمية لكل سطر (أرقام موجبة فقط)');
      return;
    }

    const payloadItems: RFQItemCreateRequest[] = newRFQ.items.map((item) => ({
      productId: Number(item.productId),
      qty: Number(item.qty)
    }));

    try {
      setLoading(true);
      await rfqAPI.create({
        userId: newRFQ.userId,
        supplierId: newRFQ.supplierId,
        items: payloadItems
      });
      toast.success('تم إنشاء طلب عرض السعر بنجاح');
      setShowNewRFQModal(false);
      setNewRFQ({
        userId: 1,
        supplierId: undefined,
        items: [createEmptyItem()]
      });
      fetchRFQs();
    } catch (err: any) {
      toast.error(err?.error || 'تعذر إنشاء طلب عرض السعر');
      console.error('Error creating RFQ:', err);
    } finally {
      setLoading(false);
    }
  };

  const handleAddItem = async (rfqId: number, item: { productId: number; qty: number; unitPrice?: number }) => {
    try {
      await rfqAPI.addItem(rfqId, item);
      toast.success("Item added to RFQ");
      fetchRFQs();
    } catch (err: any) {
      toast.error(err?.error || "Failed to add item");
      console.error("Error adding item:", err);
    }
  };

  const handleItemChange = (index: number, field: keyof NewRFQItemForm, value: string) => {
    setNewRFQ((prev) => {
      const updated = [...prev.items];
      const parsedValue = value === '' ? '' : Number(value);
      updated[index] = { ...updated[index], [field]: parsedValue } as NewRFQItemForm;
      return { ...prev, items: updated };
    });
  };

  const addItemRow = () => {
    setNewRFQ((prev) => ({
      ...prev,
      items: [...prev.items, createEmptyItem()]
    }));
  };

  const removeItemRow = (index: number) => {
    setNewRFQ((prev) => {
      if (prev.items.length === 1) {
        return prev;
      }
      const updated = prev.items.filter((_, i) => i !== index);
      return { ...prev, items: updated.length ? updated : [createEmptyItem()] };
    });
  };

  const handleConvertToPO = async (rfqId: number) => {
    try {
      setLoading(true);
      const po = await rfqAPI.convertToPO(rfqId);
      toast.success("تم إنشاء أمر الشراء بنجاح");
      fetchRFQs();
      // Optionally navigate to purchase orders page or refresh it
    } catch (err: any) {
      toast.error(err?.error || "فشل إنشاء أمر الشراء");
      console.error("Error converting RFQ:", err);
    } finally {
      setLoading(false);
    }
  };

  // Map RFQ status to frontend format
  const mapRFQToQuotation = (rfq: RFQ) => {
    // Get responses from SupplierQuotation table (only real responses, not requested RFQs)
    const responses = rfqResponses[rfq.rfqId] || [];
    
    // If RFQ has responses, show it as "received responses" instead of "pending"
    const hasResponses = responses.length > 0;
    
    const statusMap: Record<string, { status: string; statusText: string }> = {
      DRAFT: { status: 'pending', statusText: 'مسودة' },
      PENDING_APPROVAL: { 
        status: hasResponses ? 'responses' : 'pending', 
        statusText: hasResponses ? 'تم استلام الردود' : 'في الانتظار' 
      },
      CONVERTED: { status: 'awarded', statusText: 'تم الترسية' }
    };

    const mapped = statusMap[rfq.status] || { 
      status: hasResponses ? 'responses' : 'pending', 
      statusText: hasResponses ? 'تم استلام الردود' : 'في الانتظار' 
    };
    
    // Calculate total quantity for unit price calculation
    const totalQty = rfq.items.reduce((sum, item) => sum + item.qty, 0) || 1;

    // Map responses to supplier list format with actual prices from SupplierQuotation table
    const suppliersList = responses.map((response) => {
      // Calculate unit price from total amount in SupplierQuotation table
      const unitPrice = Number(response.totalAmount) / totalQty;
      return {
        name: response.supplierName,
        rating: 4.5, // Default rating, can be enhanced later
        offers: rfq.items.map((item) => {
          // Calculate price per item based on quantity proportion
          const itemPrice = (Number(response.totalAmount) * item.qty) / totalQty;
          const itemUnitPrice = itemPrice / item.qty;
          return {
            medicine: `Product ${item.productId}`,
            unitPrice: Number(itemUnitPrice.toFixed(2)),
            total: Number(itemPrice.toFixed(2)),
            leadTime: `${Math.round(response.delayTime)} أيام`,
            discount: '0٪'
          };
        }),
        totalPrice: Number(response.totalAmount),
        discountedPrice: Number(response.totalAmount),
        reliability: response.delayTime <= 3 ? 'ممتاز' : response.delayTime <= 5 ? 'جيدة' : 'متوسطة',
        responseTime: `${Math.round(response.delayTime)} أيام`
      };
    });

    // Sort by total price (lowest first) for recommendation
    const sortedSuppliers = [...suppliersList].sort((a, b) => a.totalPrice - b.totalPrice);
    const recommendedSupplier = sortedSuppliers[0]?.name;

    return {
      id: `RFQ-${rfq.rfqId}`,
      rfqId: rfq.rfqId,
      medicines: rfq.items.map(item => ({
        name: `Product ${item.productId}`,
        quantity: item.qty,
        unit: 'علبة'
      })),
      suppliers: suppliersList,
      status: mapped.status,
      statusText: mapped.statusText,
      sentDate: new Date(rfq.createdDate).toLocaleString('ar-EG'),
      deadline: new Date(new Date(rfq.createdDate).getTime() + 24 * 60 * 60 * 1000).toLocaleString('ar-EG'),
      node: 'العقدة الشمالية',
      procurementOfficer: rfq.supplierName || `User ${rfq.userId}`,
      responsesReceived: responses.length,
      totalSent: 5,
      recommendedSupplier
    };
  };

  const quotations = rfqs.map(mapRFQToQuotation);

  // Responses count: only RFQs that have actual responses in SupplierQuotation table
  const responsesCount = quotations.filter(q => q.responsesReceived > 0).length;
  const pendingCount = quotations.filter(q => q.status === 'pending').length;
  const awardedCount = quotations.filter(q => q.status === 'awarded').length;

  const filteredQuotations = quotations.filter(q => {
    if (filterStatus === 'responses') {
      // Only show RFQs that have actual responses from SupplierQuotation table
      return q.responsesReceived > 0;
    }
    if (filterStatus === 'pending' || filterStatus === 'awarded') {
      return q.status === filterStatus;
    }
    return true;
  });

  const getStatusColor = (status: string) => {
    switch (status) {
      case 'pending': return 'bg-yellow-100 text-yellow-800 border-yellow-200';
      case 'awarded': return 'bg-green-100 text-green-800 border-green-200';
      case 'closed': return 'bg-gray-100 text-gray-800 border-gray-200';
      default: return 'bg-gray-100 text-gray-800 border-gray-200';
    }
  };

  if (loading && rfqs.length === 0) {
    return (
      <div className="space-y-6">
        <div className="flex items-center justify-between">
          <div>
            <h1 className="text-gray-900 mb-2">طلبات عروض الأسعار (RFQ)</h1>
            <p className="text-gray-600">إدارة طلبات الأسعار ومقارنة عروض الموردين</p>
          </div>
        </div>
        <div className="flex flex-col items-center justify-center gap-4 p-12 bg-white rounded-xl">
          <Loader2 className="w-8 h-8 animate-spin text-blue-600" />
          <p className="text-gray-600">Loading RFQs...</p>
        </div>
      </div>
    );
  }

  if (error && rfqs.length === 0) {
    return (
      <div className="space-y-6">
        <div className="flex items-center justify-between">
          <div>
            <h1 className="text-gray-900 mb-2">طلبات عروض الأسعار (RFQ)</h1>
            <p className="text-gray-600">إدارة طلبات الأسعار ومقارنة عروض الموردين</p>
          </div>
        </div>
        <div className="flex flex-col items-center justify-center gap-4 p-12 bg-white rounded-xl">
          <AlertCircle className="w-8 h-8 text-red-600" />
          <p className="text-red-600">{error}</p>
          <button
            onClick={fetchRFQs}
            className="px-4 py-2 bg-blue-600 text-white rounded-lg hover:bg-blue-700"
          >
            Retry
          </button>
        </div>
      </div>
    );
  }

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-gray-900 mb-2">طلبات عروض الأسعار (RFQ)</h1>
          <p className="text-gray-600">إدارة طلبات الأسعار ومقارنة عروض الموردين</p>
        </div>
        <button 
          onClick={() => {
            setShowNewRFQModal(true);
            setNewRFQ({
              userId: 1,
              supplierId: undefined,
              items: [createEmptyItem()]
            });
          }}
          className="flex items-center gap-2 px-6 py-3 bg-blue-600 text-white rounded-xl hover:bg-blue-700 transition-colors shadow-lg"
        >
          <span>طلب عرض سعر جديد</span>
          <Send className="w-5 h-5 rotate-180" />
        </button>
      </div>

      {/* Info Banner */}
      <div className="bg-gradient-to-r from-purple-50 to-pink-50 border border-purple-200 rounded-xl p-4">
        <div className="flex items-start gap-3">
          <FileText className="w-5 h-5 text-purple-600 flex-shrink-0 mt-0.5" />
          <div>
            <p className="text-purple-900 font-medium mb-1">نظام ترسية العروض الذكي</p>
            <p className="text-purple-700 text-sm">
              عندما ينخفض مخزون المستودع عن الحد الأدنى، يقوم النظام تلقائياً بإرسال طلبات عروض أسعار للموردين المعتمدين. 
              بعد استلام العروض، يقوم النظام بترتيبها تلقائياً حسب: (٢) موثوقية التسليم، (٣) تاريخ أداء المورد.
            </p>
          </div>
        </div>
      </div>

      {/* Status Filter */}
      <div className="bg-white rounded-xl p-4 shadow-lg">
        <div className="flex gap-2 overflow-x-auto">
          <button
            onClick={() => setFilterStatus('all')}
            className={`px-4 py-2 rounded-lg whitespace-nowrap transition-colors ${
              filterStatus === 'all' ? 'bg-blue-600 text-white' : 'bg-gray-100 text-gray-700 hover:bg-gray-200'
            }`}
          >
            الكل ({quotations.length})
          </button>
          <button
            onClick={() => setFilterStatus('pending')}
            className={`px-4 py-2 rounded-lg whitespace-nowrap transition-colors ${
              filterStatus === 'pending' ? 'bg-yellow-600 text-white' : 'bg-gray-100 text-gray-700 hover:bg-gray-200'
            }`}
          >
            في الانتظار ({pendingCount})
          </button>
          <button
            onClick={() => setFilterStatus('responses')}
            className={`px-4 py-2 rounded-lg whitespace-nowrap transition-all font-medium shadow-sm ${
              filterStatus === 'responses' 
                ? 'bg-gradient-to-r from-purple-600 to-blue-600 text-white shadow-lg scale-105' 
                : 'bg-gray-100 text-gray-700 hover:bg-gray-200'
            }`}
          >
            الردود ({responsesCount})
          </button>
          <button
            onClick={() => setFilterStatus('awarded')}
            className={`px-4 py-2 rounded-lg whitespace-nowrap transition-colors ${
              filterStatus === 'awarded' ? 'bg-green-600 text-white' : 'bg-gray-100 text-gray-700 hover:bg-gray-200'
            }`}
          >
            تم الترسية ({awardedCount})
          </button>
        </div>
      </div>

      {/* Quotations List */}
      <div className="space-y-4">
        {filteredQuotations.length === 0 ? (
          <div className="bg-white rounded-xl p-12 text-center">
            <p className="text-gray-500">No RFQs found</p>
          </div>
        ) : (
          filteredQuotations.map((quotation) => (
            <div key={quotation.id} className="bg-white rounded-xl shadow-lg hover:shadow-xl transition-all overflow-hidden border border-gray-200">
              <div className="p-6">
                {/* Header */}
                <div className="flex items-start justify-between mb-4">
                  <div>
                    <div className="flex items-center gap-3 mb-2">
                      <span className="font-bold text-gray-900 text-lg">{quotation.id}</span>
                      <span className={`inline-flex px-3 py-1 rounded-full text-xs border ${getStatusColor(quotation.status)}`}>
                        {quotation.statusText}
                      </span>
                    </div>
                    <div className="text-sm text-gray-600 space-y-1">
                      <div>العقدة: <span className="font-medium text-gray-900">{quotation.node}</span></div>
                      <div>المسؤول: <span className="font-medium text-gray-900">{quotation.procurementOfficer}</span></div>
                    </div>
                  </div>
                  <div className="text-left">
                    <div className="text-sm text-gray-600 mb-1">الردود المستلمة</div>
                    <div className="text-2xl font-bold text-blue-600">{quotation.responsesReceived}/{quotation.totalSent}</div>
                  </div>
                </div>

                {/* Medicines */}
                {quotation.medicines.length > 0 && (
                  <div className="bg-gray-50 rounded-lg p-4 mb-4">
                    <div className="font-medium text-gray-900 mb-2">الأدوية المطلوبة:</div>
                    <div className="space-y-1">
                      {quotation.medicines.map((med, index) => (
                        <div key={index} className="text-sm text-gray-700">
                          • {med.name} - {med.quantity} {med.unit}
                        </div>
                      ))}
                    </div>
                  </div>
                )}

                {/* Supplier Quotations/Responses */}
                {quotation.suppliers.length > 0 && (
                  <div className="bg-blue-50 border border-blue-200 rounded-lg p-4 mb-4">
                    <div className="font-medium text-gray-900 mb-3 flex items-center gap-2">
                      <span>عروض الموردين:</span>
                      <span className="text-sm font-normal text-blue-600">({quotation.suppliers.length} عرض)</span>
                    </div>
                    <div className="space-y-3">
                      {quotation.suppliers.map((supplier, index) => (
                        <div key={index} className="bg-white rounded-lg p-3 border border-blue-100">
                          <div className="flex items-center justify-between mb-2">
                            <div className="font-semibold text-gray-900">{supplier.name}</div>
                            <div className="text-sm text-gray-600">
                              <span className="font-medium">وقت التسليم: </span>
                              {supplier.responseTime}
                            </div>
                          </div>
                          <div className="space-y-1 mb-2">
                            {supplier.offers.map((offer, offerIndex) => {
                              const medicine = quotation.medicines[offerIndex];
                              const quantity = medicine?.quantity || Math.round(offer.total / offer.unitPrice);
                              return (
                                <div key={offerIndex} className="flex items-center justify-between text-sm">
                                  <span className="text-gray-700">{offer.medicine}</span>
                                  <div className="flex items-center gap-3">
                                    <span className="text-gray-600">
                                      {offer.unitPrice.toFixed(2)} × {quantity}
                                    </span>
                                    <span className="font-medium text-gray-900">
                                      = {offer.total.toFixed(2)} ج.م
                                    </span>
                                  </div>
                                </div>
                              );
                            })}
                          </div>
                          <div className="flex items-center justify-between pt-2 border-t border-gray-200">
                            <span className="text-sm text-gray-600">إجمالي السعر:</span>
                            <span className="text-lg font-bold text-blue-600">
                              {supplier.totalPrice.toFixed(2)} ج.م
                            </span>
                          </div>
                        </div>
                      ))}
                    </div>
                    {quotation.recommendedSupplier && (
                      <div className="mt-3 p-2 bg-green-50 border border-green-200 rounded text-sm text-green-800">
                        <span className="font-medium">المورد الموصى به: </span>
                        {quotation.recommendedSupplier}
                      </div>
                    )}
                  </div>
                )}

                {/* Actions */}
                <div className="flex gap-2">
                  <button
                    onClick={() => setSelectedQuotation(quotation)}
                    className="flex-1 px-4 py-2 bg-blue-600 text-white rounded-lg hover:bg-blue-700 transition-colors"
                  >
                    عرض التفاصيل الكاملة
                  </button>
                  {quotation.rfqId && quotation.responsesReceived > 0 && quotation.status !== 'awarded' && (
                    <button
                      onClick={() => handleConvertToPO(quotation.rfqId)}
                      disabled={loading}
                      className="px-6 py-3 bg-green-600 text-white rounded-lg hover:bg-green-700 active:bg-green-800 transition-all font-semibold shadow-lg flex items-center justify-center gap-2 min-w-[160px] disabled:opacity-50 disabled:cursor-not-allowed"
                    >
                      {loading ? (
                        <>
                          <Loader2 className="w-4 h-4 animate-spin" />
                          <span>جاري الإنشاء...</span>
                        </>
                      ) : (
                        <>
                          <ShoppingCart className="w-4 h-4" />
                          <span>إنشاء أمر شراء</span>
                        </>
                      )}
                    </button>
                  )}
                </div>
              </div>
            </div>
          ))
        )}
      </div>

      {/* New RFQ Modal */}
      {showNewRFQModal && (
        <div className="fixed inset-0 bg-black bg-opacity-50 flex items-center justify-center z-50 p-4">
          <div className="bg-white rounded-2xl max-w-2xl w-full max-h-[90vh] overflow-y-auto">
            <div className="sticky top-0 bg-white border-b border-gray-200 p-6">
              <div className="flex items-center justify-between">
                <div>
                  <h2 className="text-gray-900 mb-1">طلب عرض سعر جديد</h2>
                </div>
                <button
                  onClick={() => setShowNewRFQModal(false)}
                  className="text-gray-500 hover:text-gray-700 text-2xl"
                >
                  ×
                </button>
              </div>
            </div>

            <div className="p-6 space-y-6">
              <div className="grid grid-cols-1 lg:grid-cols-2 gap-4">
                <div className="space-y-2">
                  <label className="text-gray-700">معرّف المستخدم</label>
                  <input
                    type="number"
                    value={newRFQ.userId}
                    onChange={(e) => setNewRFQ({ ...newRFQ, userId: parseInt(e.target.value) || 1 })}
                    className="w-full px-4 py-2 border border-gray-300 rounded-lg focus:outline-none focus:border-blue-500"
                  />
                </div>

                <div className="space-y-2">
                  <div className="flex items-center justify-between text-gray-700">
                    <label>المورد</label>
                    {suppliersLoading && <span className="text-xs text-gray-500">يتم التحميل...</span>}
                  </div>
                  <select
                    value={newRFQ.supplierId ?? ''}
                    onChange={(e) =>
                      setNewRFQ({ ...newRFQ, supplierId: e.target.value ? parseInt(e.target.value) : undefined })
                    }
                    className="w-full px-4 py-2 border border-gray-300 rounded-lg focus:outline-none focus:border-blue-500 bg-white"
                  >
                    <option value="">اختر المورد من القائمة</option>
                    {suppliers.map((supplier) => (
                      <option key={supplier.supplierId} value={supplier.supplierId}>
                        {supplier.supplierName}
                      </option>
                    ))}
                  </select>
                  {(!suppliersLoading && suppliers.length === 0) && (
                    <p className="text-xs text-red-500">لا توجد بيانات مورّدين متاحة - تأكد من إضافة مورّدين أولا</p>
                  )}
                </div>
              </div>

              <div className="space-y-3">
                <div className="flex items-center justify-between">
                  <label className="text-gray-700 font-medium">المنتجات المطلوبة</label>
                  <button
                    type="button"
                    onClick={addItemRow}
                    className="inline-flex items-center gap-2 px-3 py-2 text-sm rounded-lg border border-blue-200 text-blue-600 hover:bg-blue-50 transition-colors"
                  >
                    <Plus className="w-4 h-4" /> إضافة منتج
                  </button>
                </div>
                <p className="text-sm text-gray-500">استخدم معرّف المنتج والكمية كما هي محفوظة في قاعدة البيانات.</p>

                {newRFQ.items.map((item, index) => (
                  <div key={index} className="grid grid-cols-12 gap-3 border border-gray-200 rounded-xl p-4 bg-gray-50">
                    <div className="col-span-12 md:col-span-5 space-y-1">
                      <label className="text-sm text-gray-600">معرّف المنتج</label>
                      <input
                        type="number"
                        min={1}
                        value={item.productId}
                        onChange={(e) => handleItemChange(index, 'productId', e.target.value)}
                        className="w-full px-3 py-2 border border-gray-300 rounded-lg focus:outline-none focus:border-blue-500"
                      />
                    </div>
                    <div className="col-span-12 md:col-span-5 space-y-1">
                      <label className="text-sm text-gray-600">الكمية المطلوبة</label>
                      <input
                        type="number"
                        min={1}
                        value={item.qty}
                        onChange={(e) => handleItemChange(index, 'qty', e.target.value)}
                        className="w-full px-3 py-2 border border-gray-300 rounded-lg focus:outline-none focus:border-blue-500"
                      />
                    </div>
                    <div className="col-span-12 md:col-span-2 flex items-end">
                      <button
                        type="button"
                        onClick={() => removeItemRow(index)}
                        disabled={newRFQ.items.length === 1}
                        className="w-full px-3 py-2 text-sm rounded-lg border border-red-200 text-red-600 hover:bg-red-50 transition-colors disabled:opacity-50"
                      >
                        إزالة
                      </button>
                    </div>
                  </div>
                ))}
              </div>

              <button
                onClick={handleCreateRFQ}
                disabled={loading}
                className="w-full px-4 py-3 bg-blue-600 text-white rounded-xl hover:bg-blue-700 transition-colors disabled:opacity-50 flex items-center justify-center gap-2"
              >
                {loading ? <Loader2 className="w-5 h-5 animate-spin" /> : 'إنشاء RFQ'}
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Detail Modal */}
      {selectedQuotation && (
        <div className="fixed inset-0 bg-black bg-opacity-50 flex items-center justify-center z-50 p-4">
          <div className="bg-white rounded-2xl max-w-5xl w-full max-h-[90vh] overflow-y-auto">
            <div className="sticky top-0 bg-white border-b border-gray-200 p-6">
              <div className="flex items-center justify-between">
                <div>
                  <h2 className="text-gray-900 mb-1">تفاصيل طلب عرض السعر</h2>
                  <p className="text-gray-600">{selectedQuotation.id}</p>
                </div>
                <button
                  onClick={() => setSelectedQuotation(null)}
                  className="text-gray-500 hover:text-gray-700 text-2xl"
                >
                  ×
                </button>
              </div>
            </div>

            <div className="p-6 space-y-6">
              <div className="text-sm text-gray-600">
                <p>Status: {selectedQuotation.statusText}</p>
                <p>Created: {selectedQuotation.sentDate}</p>
              </div>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
