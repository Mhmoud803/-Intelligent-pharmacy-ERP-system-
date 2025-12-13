import { useState, useEffect } from 'react';
import { FileText, TrendingDown, Star, Clock, CheckCircle, Send, Filter, Plus, X, Loader2, AlertCircle, User, Calendar, Package, Trash2, Upload } from 'lucide-react';
import { rfqAPI, RFQ } from '../services/api';
import { toast } from 'sonner';
import { RFQPDFUploadModal } from './RFQPDFUploadModal';

export function PriceQuotations() {
  const [selectedQuotation, setSelectedQuotation] = useState<any>(null);
  const [filterStatus, setFilterStatus] = useState('all');
  const [showNewRFQModal, setShowNewRFQModal] = useState(false);
  const [rfqs, setRfqs] = useState<RFQ[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [uploadingRFQId, setUploadingRFQId] = useState<number | null>(null);
  const [newRFQ, setNewRFQ] = useState({
    userId: 1, // Default user ID
    supplierId: undefined as number | undefined,
    items: [{ productId: 0, qty: 0, unitPrice: 0 }]
  });

  // Fetch RFQs from API
  useEffect(() => {
    fetchRFQs();
  }, []);

  const fetchRFQs = async () => {
    try {
      setLoading(true);
      setError(null);
      const data = await rfqAPI.getAll();
      console.log("Fetched RFQs:", data);
      setRfqs(Array.isArray(data) ? data : []);
    } catch (err: any) {
      console.error("Error fetching RFQs:", err);
      const errorMessage = err?.error || err?.message || "Failed to fetch RFQs";
      setError(errorMessage);
      toast.error(errorMessage);
      setRfqs([]); // Set empty array on error
    } finally {
      setLoading(false);
    }
  };

  const handleCreateRFQ = async () => {
    try {
      setLoading(true);
      // Validate items
      const validItems = newRFQ.items.filter(item => item.productId > 0 && item.qty > 0);
      if (validItems.length === 0) {
        toast.error("يجب إضافة منتج واحد على الأقل");
        return;
      }

      // Create RFQ
      const rfq = await rfqAPI.create({
        userId: newRFQ.userId,
        supplierId: newRFQ.supplierId
      });

      // Add items to RFQ
      for (const item of validItems) {
        await rfqAPI.addItem(rfq.rfqId, {
          productId: item.productId,
          qty: item.qty,
          unitPrice: item.unitPrice
        });
      }

      toast.success("تم إنشاء RFQ بنجاح");
      setShowNewRFQModal(false);
      setNewRFQ({
        userId: 1,
        supplierId: undefined,
        items: [{ productId: 0, qty: 0, unitPrice: 0 }]
      });
      fetchRFQs();
    } catch (err: any) {
      toast.error(err?.error || "فشل في إنشاء RFQ");
      console.error("Error creating RFQ:", err);
    } finally {
      setLoading(false);
    }
  };

  const addItemRow = () => {
    setNewRFQ({
      ...newRFQ,
      items: [...newRFQ.items, { productId: 0, qty: 0, unitPrice: 0 }]
    });
  };

  const removeItemRow = (index: number) => {
    const newItems = newRFQ.items.filter((_, i) => i !== index);
    if (newItems.length === 0) {
      newItems.push({ productId: 0, qty: 0, unitPrice: 0 });
    }
    setNewRFQ({ ...newRFQ, items: newItems });
  };

  const updateItem = (index: number, field: 'productId' | 'qty' | 'unitPrice', value: number) => {
    const newItems = [...newRFQ.items];
    newItems[index] = { ...newItems[index], [field]: value };
    setNewRFQ({ ...newRFQ, items: newItems });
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

  const handleConvertToPO = async (rfqId: number) => {
    try {
      const po = await rfqAPI.convertToPO(rfqId);
      toast.success("RFQ converted to Purchase Order successfully");
      fetchRFQs();
    } catch (err: any) {
      toast.error(err?.error || "Failed to convert RFQ to PO");
      console.error("Error converting RFQ:", err);
    }
  };

  // Map RFQ status to frontend format
  const mapRFQToQuotation = (rfq: RFQ) => {
    const statusMap: Record<string, { status: string; statusText: string }> = {
      'DRAFT': { status: 'pending', statusText: 'مسودة' },
      'PENDING_APPROVAL': { status: 'pending', statusText: 'في الانتظار' },
      'QUOTED': { status: 'quoted', statusText: 'تم الاقتباس' },
      'CONVERTED': { status: 'awarded', statusText: 'تم الترسية' }
    };

    const mapped = statusMap[rfq.status] || { status: 'pending', statusText: 'في الانتظار' };

    return {
      id: `RFQ-${rfq.rfqId}`,
      rfqId: rfq.rfqId,
      medicines: rfq.items.map(item => ({
        name: `Product ${item.productId}`,
        quantity: item.qty,
        unit: 'علبة'
      })),
      suppliers: rfq.supplierName ? [{
        name: rfq.supplierName,
        rating: 4.5,
        offers: rfq.items.map(item => ({
          medicine: `Product ${item.productId}`,
          unitPrice: item.unitPrice || 0,
          total: (item.unitPrice || 0) * item.qty,
          leadTime: '٣ أيام',
          discount: '٥٪'
        })),
        totalPrice: rfq.items.reduce((sum, item) => sum + ((item.unitPrice || 0) * item.qty), 0),
        discountedPrice: rfq.items.reduce((sum, item) => sum + ((item.unitPrice || 0) * item.qty), 0) * 0.95,
        reliability: 'ممتاز',
        responseTime: '٢ ساعة'
      }] : [],
      status: mapped.status,
      statusText: mapped.statusText,
      sentDate: new Date(rfq.createdDate).toLocaleString('ar-EG'),
      deadline: new Date(new Date(rfq.createdDate).getTime() + 24 * 60 * 60 * 1000).toLocaleString('ar-EG'),
      node: 'العقدة الشمالية',
      procurementOfficer: `User ${rfq.userId}`,
      responsesReceived: rfq.supplierName ? 1 : 0,
      totalSent: 5,
      recommendedSupplier: rfq.supplierName || undefined
    };
  };

  const quotations = rfqs.map(mapRFQToQuotation);

  const filteredQuotations = quotations.filter(q => {
    return filterStatus === 'all' || q.status === filterStatus;
  });

  const getStatusColor = (status: string) => {
    switch (status) {
      case 'pending': return 'bg-yellow-100 text-yellow-800 border-yellow-200';
      case 'quoted': return 'bg-purple-100 text-purple-800 border-purple-200';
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
              items: [{ productId: 0, qty: 0, unitPrice: 0 }]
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
            في الانتظار ({quotations.filter(q => q.status === 'pending').length})
          </button>
          <button
            onClick={() => setFilterStatus('awarded')}
            className={`px-4 py-2 rounded-lg whitespace-nowrap transition-colors ${
              filterStatus === 'awarded' ? 'bg-green-600 text-white' : 'bg-gray-100 text-gray-700 hover:bg-gray-200'
            }`}
          >
            تم الترسية ({quotations.filter(q => q.status === 'awarded').length})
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

                {/* Actions */}
                <div className="flex gap-2">
                  <button
                    onClick={() => setSelectedQuotation(quotation)}
                    className="flex-1 px-4 py-2 bg-blue-600 text-white rounded-lg hover:bg-blue-700 transition-colors"
                  >
                    عرض التفاصيل الكاملة
                  </button>
                  {quotation.rfqId && (
                    <button
                      onClick={() => setUploadingRFQId(quotation.rfqId)}
                      className="px-4 py-2 bg-purple-600 text-white rounded-lg hover:bg-purple-700 transition-colors flex items-center gap-2"
                      title="Upload Supplier RFQ PDF"
                    >
                      <Upload className="w-4 h-4" />
                      رفع PDF
                    </button>
                  )}
                  {quotation.status === 'pending' && quotation.rfqId && (
                    <button 
                      onClick={() => handleConvertToPO(quotation.rfqId)}
                      className="px-4 py-2 bg-green-600 text-white rounded-lg hover:bg-green-700 transition-colors"
                    >
                      تحويل إلى أمر شراء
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
              <div className="grid grid-cols-2 gap-4">
                <div className="space-y-2">
                  <label className="text-gray-700">User ID:</label>
                  <input
                    type="number"
                    value={newRFQ.userId}
                    onChange={(e) => setNewRFQ({ ...newRFQ, userId: parseInt(e.target.value) || 1 })}
                    className="w-full px-4 py-2 border border-gray-300 rounded-lg focus:outline-none focus:border-blue-500"
                  />
                </div>

                <div className="space-y-2">
                  <label className="text-gray-700">Supplier ID (اختياري):</label>
                  <input
                    type="number"
                    value={newRFQ.supplierId || ''}
                    onChange={(e) => setNewRFQ({ ...newRFQ, supplierId: e.target.value ? parseInt(e.target.value) : undefined })}
                    className="w-full px-4 py-2 border border-gray-300 rounded-lg focus:outline-none focus:border-blue-500"
                  />
                </div>
              </div>

              {/* Items Section */}
              <div className="space-y-4">
                <div className="flex items-center justify-between">
                  <label className="text-gray-700 font-medium">الأصناف:</label>
                  <button
                    onClick={addItemRow}
                    className="px-3 py-1 text-sm bg-blue-600 text-white rounded-lg hover:bg-blue-700 transition-colors"
                  >
                    <Plus className="w-4 h-4 inline mr-1" />
                    إضافة صنف
                  </button>
                </div>

                <div className="space-y-3">
                  {newRFQ.items.map((item, index) => (
                    <div key={index} className="grid grid-cols-12 gap-2 items-end p-3 bg-gray-50 rounded-lg">
                      <div className="col-span-4">
                        <label className="text-xs text-gray-600 mb-1 block">Product ID</label>
                        <input
                          type="number"
                          value={item.productId || ''}
                          onChange={(e) => updateItem(index, 'productId', parseInt(e.target.value) || 0)}
                          placeholder="Product ID"
                          className="w-full px-3 py-2 border border-gray-300 rounded-lg focus:outline-none focus:border-blue-500 text-sm"
                        />
                      </div>
                      <div className="col-span-3">
                        <label className="text-xs text-gray-600 mb-1 block">الكمية</label>
                        <input
                          type="number"
                          value={item.qty || ''}
                          onChange={(e) => updateItem(index, 'qty', parseInt(e.target.value) || 0)}
                          placeholder="Quantity"
                          className="w-full px-3 py-2 border border-gray-300 rounded-lg focus:outline-none focus:border-blue-500 text-sm"
                        />
                      </div>
                      <div className="col-span-3">
                        <label className="text-xs text-gray-600 mb-1 block">السعر (اختياري)</label>
                        <input
                          type="number"
                          step="0.01"
                          value={item.unitPrice || ''}
                          onChange={(e) => updateItem(index, 'unitPrice', parseFloat(e.target.value) || 0)}
                          placeholder="Price"
                          className="w-full px-3 py-2 border border-gray-300 rounded-lg focus:outline-none focus:border-blue-500 text-sm"
                        />
                      </div>
                      <div className="col-span-2">
                        {newRFQ.items.length > 1 && (
                          <button
                            onClick={() => removeItemRow(index)}
                            className="w-full px-3 py-2 bg-red-600 text-white rounded-lg hover:bg-red-700 transition-colors text-sm"
                          >
                            <X className="w-4 h-4 inline" />
                          </button>
                        )}
                      </div>
                    </div>
                  ))}
                </div>
              </div>

              <div className="flex gap-3 pt-4 border-t">
                <button
                  onClick={handleCreateRFQ}
                  disabled={loading}
                  className="flex-1 px-4 py-2 bg-blue-600 text-white rounded-lg hover:bg-blue-700 transition-colors disabled:opacity-50"
                >
                  {loading ? <Loader2 className="w-5 h-5 animate-spin mx-auto" /> : "إنشاء RFQ"}
                </button>
                <button
                  onClick={() => {
                    setShowNewRFQModal(false);
                    setNewRFQ({
                      userId: 1,
                      supplierId: undefined,
                      items: [{ productId: 0, qty: 0, unitPrice: 0 }]
                    });
                  }}
                  className="px-4 py-2 bg-gray-200 text-gray-700 rounded-lg hover:bg-gray-300 transition-colors"
                >
                  إلغاء
                </button>
              </div>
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

      {/* PDF Upload Modal */}
      {uploadingRFQId && (
        <RFQPDFUploadModal
          rfqId={uploadingRFQId}
          isOpen={true}
          onClose={() => setUploadingRFQId(null)}
          onSuccess={() => {
            setUploadingRFQId(null);
            fetchRFQs();
          }}
        />
      )}
    </div>
  );
}
