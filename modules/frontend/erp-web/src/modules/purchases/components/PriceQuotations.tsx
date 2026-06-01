import { useState, useEffect } from 'react';
import { FileText, CheckCircle, Send, Plus, X, Loader2, AlertCircle, Package, Upload, ChevronDown, ChevronUp, Truck, FileCheck, FileX, Brain, Sparkles, Edit2 } from 'lucide-react';
import { rfqAPI, RFQ, RFQRecommendationResponse } from '../services/api';
import { toast } from 'sonner';
import { RFQPDFUploadModal } from './RFQPDFUploadModal';
import { RFQManualEntryModal } from './RFQManualEntryModal';
import Select from 'react-select';
import { useQuery } from '@tanstack/react-query';
import { supplierAPI } from '../services/api';
import { productsApi } from '../../inventory/lib/api/products';
export function PriceQuotations() {
  const [selectedQuotation, setSelectedQuotation] = useState<any>(null);
  const [selectedRFQ, setSelectedRFQ] = useState<RFQ | null>(null); // For details modal with full data
  const [expandedResponses, setExpandedResponses] = useState<Set<number>>(new Set());
  const [filterStatus, setFilterStatus] = useState('all');
  const [showNewRFQModal, setShowNewRFQModal] = useState(false);
  const [rfqs, setRfqs] = useState<RFQ[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [uploadingRFQId, setUploadingRFQId] = useState<number | null>(null);
  const [manualEntryRFQId, setManualEntryRFQId] = useState<number | null>(null);
  const [recommendingRFQId, setRecommendingRFQId] = useState<number | null>(null);
  const [recommendations, setRecommendations] = useState<Record<number, RFQRecommendationResponse>>({});
  const [recommendationErrors, setRecommendationErrors] = useState<Record<number, string>>({});
  const [newRFQ, setNewRFQ] = useState({
    userId: 1, // Default user ID
    supplierIds: [] as number[],
    items: [{ productId: "", qty: 0, unitPrice: 0 }]
  });
  
  const { data: suppliersLookup = [], isLoading: loadingSuppliers } = useQuery({
    queryKey: ['suppliersLookup'],
    queryFn: supplierAPI.getLookups,
  });

  const { data: productsLookup = [], isLoading: loadingProducts } = useQuery({
    queryKey: ['productsLookup'],
    queryFn: productsApi.getLookups,
  });

  const supplierOptions = suppliersLookup.map(s => ({ value: s.id, label: s.name }));
  const productOptions = productsLookup.map(p => ({ value: p.id, label: p.name }));
  
  // Toggle supplier response expansion
  const toggleResponseExpansion = (quotationId: number) => {
    setExpandedResponses(prev => {
      const newSet = new Set(prev);
      if (newSet.has(quotationId)) {
        newSet.delete(quotationId);
      } else {
        newSet.add(quotationId);
      }
      return newSet;
    });
  };
  
  // Open detail modal with full RFQ data
  const openDetailModal = (quotation: any) => {
    const rfq = rfqs.find(r => r.rfqId === quotation.rfqId);
    setSelectedRFQ(rfq || null);
    setSelectedQuotation(quotation);
  };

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
      const validItems = newRFQ.items.filter((item: any) => item.productId && item.productId !== "" && item.qty > 0);
      if (validItems.length === 0) {
        toast.error("يجب إضافة منتج واحد على الأقل");
        return;
      }

      // Create RFQ
      const rfq = await rfqAPI.create({
        userId: newRFQ.userId,
        supplierIds: newRFQ.supplierIds.length > 0 ? newRFQ.supplierIds : undefined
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
        supplierIds: [],
        items: [{ productId: "", qty: 0, unitPrice: 0 }]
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
      items: [...newRFQ.items, { productId: "", qty: 0, unitPrice: 0 }]
    });
  };

  const removeItemRow = (index: number) => {
    const newItems = newRFQ.items.filter((_, i) => i !== index);
    if (newItems.length === 0) {
      newItems.push({ productId: "", qty: 0, unitPrice: 0 });
    }
    setNewRFQ({ ...newRFQ, items: newItems });
  };

  const updateItem = (index: number, field: 'productId' | 'qty' | 'unitPrice', value: any) => {
    const newItems = [...newRFQ.items];
    newItems[index] = { ...newItems[index], [field]: value };
    setNewRFQ({ ...newRFQ, items: newItems });
  };

  const handleConvertToPO = async (rfqId: number) => {
    try {
      await rfqAPI.convertToPO(rfqId);
      toast.success("RFQ converted to Purchase Order successfully");
      fetchRFQs();
    } catch (err: any) {
      toast.error(err?.error || "Failed to convert RFQ to PO");
      console.error("Error converting RFQ:", err);
    }
  };

  const handleRunRecommendation = async (rfqId: number) => {
    try {
      setRecommendingRFQId(rfqId);
      setRecommendationErrors(prev => {
        const next = { ...prev };
        delete next[rfqId];
        return next;
      });

      const result = await rfqAPI.recommendSuppliers(rfqId, {
        objective: 'balanced',
        costWeight: 1,
        performanceWeight: 1,
      });

      setRecommendations(prev => ({ ...prev, [rfqId]: result }));
      toast.success('تم توليد توصية الموردين بنجاح');
    } catch (err: any) {
      const message = err?.error || err?.message || 'فشل في توليد التوصية';
      setRecommendationErrors(prev => ({ ...prev, [rfqId]: message }));
      toast.error(message);
    } finally {
      setRecommendingRFQId(null);
    }
  };

  // Map RFQ to frontend format using real data from backend
  const mapRFQToQuotation = (rfq: RFQ) => {
    const statusMap: Record<string, { status: string; statusText: string }> = {
      'DRAFT': { status: 'pending', statusText: 'مسودة' },
      'PENDING_APPROVAL': { status: 'pending', statusText: 'في الانتظار' },
      'QUOTED': { status: 'quoted', statusText: 'تم الاقتباس' },
      'CONVERTED': { status: 'awarded', statusText: 'تم الترسية' }
    };

    const mapped = statusMap[rfq.status] || { status: 'pending', statusText: rfq.statusArabic || 'في الانتظار' };

    return {
      id: `RFQ-${rfq.rfqId}`,
      rfqId: rfq.rfqId,
      // Use real product names from backend
      medicines: rfq.items.map(item => ({
        name: item.productName || 'منتج غير معروف',
        sku: item.productSku || '',
        quantity: item.qty,
        unit: 'وحدة'
      })),
      status: mapped.status,
      statusText: rfq.statusArabic || mapped.statusText,
      sentDate: new Date(rfq.createdDate).toLocaleString('ar-EG'),
      deadline: new Date(new Date(rfq.createdDate).getTime() + 24 * 60 * 60 * 1000).toLocaleString('ar-EG'),
      node: '—',
      procurementOfficer: rfq.userName || `مستخدم ${rfq.userId}`,
      // Use real response counts from backend
      responsesReceived: rfq.responsesReceived || 0,
      totalSent: rfq.suppliersInvited,
      recommendedSupplier: recommendations[rfq.rfqId]?.recommendedSuppliers?.[0]?.name || rfq.bestQuoteSupplier || rfq.supplierName || undefined,
      // Conversion control from backend
      canConvertToPO: rfq.canConvertToPO ?? false,
      conversionBlockReason: rfq.conversionBlockReason,
      bestQuoteTotal: rfq.bestQuoteTotal,
      recommendation: recommendations[rfq.rfqId],
      recommendationError: recommendationErrors[rfq.rfqId],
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
              supplierIds: [],
              items: [{ productId: "", qty: 0, unitPrice: 0 }]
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
          <Brain className="w-5 h-5 text-purple-600 flex-shrink-0 mt-0.5" />
          <div>
            <p className="text-purple-900 font-medium mb-1">نظام ترسية العروض الذكي</p>
            <p className="text-purple-700 text-sm">
              عندما ينخفض مخزون المستودع عن الحد الأدنى، يقوم النظام تلقائياً بإرسال طلبات عروض أسعار للموردين المعتمدين. 
              بعد استلام عروض الموردين ورفع ملفات PDF، يتم توليد توصية AI باستخدام الأسعار الفعلية وبيانات الأداء.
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
                    <div className="text-2xl font-bold text-blue-600">
                      {quotation.totalSent != null
                        ? `${quotation.responsesReceived}/${quotation.totalSent}`
                        : quotation.responsesReceived}
                    </div>
                  </div>
                </div>

                {/* Products/Medicines */}
                {quotation.medicines.length > 0 && (
                  <div className="bg-gray-50 rounded-lg p-4 mb-4">
                    <div className="font-medium text-gray-900 mb-2">الأصناف المطلوبة ({quotation.medicines.length}):</div>
                    <div className="space-y-2">
                      {quotation.medicines.slice(0, 3).map((med, index) => (
                        <div key={index} className="flex items-center justify-between text-sm">
                          <span className="text-gray-900 font-medium">{med.name}</span>
                          <div className="flex items-center gap-2">
                            {med.sku && <span className="text-gray-500 text-xs">({med.sku})</span>}
                            <span className="bg-blue-100 text-blue-800 px-2 py-0.5 rounded text-xs">
                              {med.quantity} {med.unit}
                            </span>
                          </div>
                        </div>
                      ))}
                      {quotation.medicines.length > 3 && (
                        <div className="text-xs text-gray-500 mt-1">
                          +{quotation.medicines.length - 3} أصناف أخرى...
                        </div>
                      )}
                    </div>
                  </div>
                )}
                
                {/* Best Quote Info */}
                {quotation.bestQuoteTotal && quotation.bestQuoteTotal > 0 && (
                  <div className="bg-green-50 rounded-lg p-3 mb-4 flex items-center justify-between">
                    <div>
                      <span className="text-sm text-green-700">أفضل عرض سعر:</span>
                      <span className="font-bold text-green-900 mr-2">{quotation.bestQuoteTotal.toLocaleString('ar-EG')} ج.م</span>
                    </div>
                    {quotation.recommendedSupplier && (
                      <span className="text-sm text-green-600">من: {quotation.recommendedSupplier}</span>
                    )}
                  </div>
                )}

                {/* AI Recommendation Result */}
                {quotation.recommendation && (
                  <div className="bg-indigo-50 border border-indigo-200 rounded-lg p-3 mb-4">
                    <div className="flex items-center gap-2 text-indigo-900 font-medium mb-2">
                      <Sparkles className="w-4 h-4" />
                      توصية الذكاء الاصطناعي
                      {quotation.recommendation.aiMode === 'fallback-heuristic' && (
                        <span className="text-xs px-2 py-0.5 rounded-full bg-amber-100 text-amber-800 border border-amber-300">
                          وضع احتياطي (الأقل سعراً)
                        </span>
                      )}
                      {quotation.recommendation.aiMode === 'ai' && (
                        <span className="text-xs px-2 py-0.5 rounded-full bg-emerald-100 text-emerald-800 border border-emerald-300">
                          نموذج الذكاء الاصطناعي
                        </span>
                      )}
                    </div>
                    <div className="grid grid-cols-1 md:grid-cols-3 gap-2 text-sm">
                      <div className="text-indigo-800">
                        الموردون الموصى بهم: {quotation.recommendation.recommendedSuppliers?.map((s: any) => s.name).join('، ') || '—'}
                      </div>
                      <div className="text-indigo-800">
                        التكلفة الإجمالية: {quotation.recommendation.summary?.totalCost?.toLocaleString('ar-EG') || '—'}
                      </div>
                      <div className="text-indigo-800">
                        متوسط الأداء: {quotation.recommendation.summary?.avgPerformanceScore?.toFixed?.(4) || '—'}
                      </div>
                    </div>
                  </div>
                )}

                {quotation.recommendationError && (
                  <div className="mb-4 text-sm text-red-700 bg-red-50 border border-red-200 rounded-lg p-3">
                    {quotation.recommendationError}
                  </div>
                )}

                {/* Actions */}
                <div className="flex gap-2 flex-wrap">
                  <button
                    onClick={() => openDetailModal(quotation)}
                    className="flex-1 min-w-[140px] px-4 py-2 bg-blue-600 text-white rounded-lg hover:bg-blue-700 transition-colors"
                  >
                    عرض التفاصيل الكاملة
                  </button>
                  {quotation.rfqId && (
                    <button
                      onClick={() => setUploadingRFQId(quotation.rfqId)}
                      className="px-4 py-2 bg-purple-600 text-white rounded-lg hover:bg-purple-700 transition-colors flex items-center gap-2"
                      title="رفع عرض سعر المورد"
                    >
                      <Upload className="w-4 h-4" />
                      رفع PDF
                    </button>
                  )}
                  {quotation.rfqId && (
                    <button
                      onClick={() => setManualEntryRFQId(quotation.rfqId)}
                      className="px-4 py-2 bg-blue-500 text-white rounded-lg hover:bg-blue-600 transition-colors flex items-center gap-2"
                      title="إدخال عرض سعر يدوياً"
                    >
                      <Edit2 className="w-4 h-4" />
                      إدخال يدوي
                    </button>
                  )}
                  {quotation.rfqId && (
                    <button
                      onClick={() => handleRunRecommendation(quotation.rfqId)}
                      disabled={recommendingRFQId === quotation.rfqId || quotation.responsesReceived <= 0}
                      title={quotation.responsesReceived <= 0 ? 'ارفع عروض الموردين أولاً' : 'تشغيل التوصية'}
                      className={`px-4 py-2 rounded-lg transition-colors flex items-center gap-2 ${
                        quotation.responsesReceived > 0
                          ? 'bg-indigo-600 text-white hover:bg-indigo-700'
                          : 'bg-gray-300 text-gray-500 cursor-not-allowed'
                      }`}
                    >
                      {recommendingRFQId === quotation.rfqId ? (
                        <Loader2 className="w-4 h-4 animate-spin" />
                      ) : (
                        <Brain className="w-4 h-4" />
                      )}
                      توصية AI
                    </button>
                  )}
                  {quotation.status !== 'awarded' && quotation.rfqId && (
                    <button 
                      onClick={() => quotation.canConvertToPO && handleConvertToPO(quotation.rfqId)}
                      disabled={!quotation.canConvertToPO}
                      title={quotation.conversionBlockReason || 'تحويل إلى أمر شراء'}
                      className={`px-4 py-2 rounded-lg transition-colors flex items-center gap-1 ${
                        quotation.canConvertToPO 
                          ? 'bg-green-600 text-white hover:bg-green-700 cursor-pointer' 
                          : 'bg-gray-300 text-gray-500 cursor-not-allowed'
                      }`}
                    >
                      <CheckCircle className="w-4 h-4" />
                      تحويل إلى أمر شراء
                    </button>
                  )}
                </div>
                
                {/* Conversion Block Message */}
                {!quotation.canConvertToPO && quotation.status !== 'awarded' && quotation.conversionBlockReason && (
                  <div className="mt-2 text-xs text-orange-600 flex items-center gap-1">
                    <AlertCircle className="w-3 h-3" />
                    {quotation.conversionBlockReason}
                  </div>
                )}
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
              <div className="space-y-2">
                <label className="text-gray-700">المورد (اختياري):</label>
                <Select
                    isMulti={true}
                    options={supplierOptions}
                    isLoading={loadingSuppliers}
                    value={supplierOptions.filter(o => newRFQ.supplierIds.includes(o.value))}
                    onChange={(options: any) => setNewRFQ({ ...newRFQ, supplierIds: options ? options.map((o: any) => o.value) : [] })}
                    isClearable
                    placeholder="ابحث عن موردين..."
                    className="react-select-container"
                    classNamePrefix="react-select"
                  />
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
                      <div className="col-span-7">
                        <label className="text-xs text-gray-600 mb-1 block">المنتج</label>
                        <Select
                          options={productOptions}
                          isLoading={loadingProducts}
                          value={productOptions.find(o => o.value === item.productId) || null}
                          onChange={(option) => updateItem(index, 'productId', option ? option.value : "")}
                          placeholder="اختر المنتج..."
                          className="react-select-container text-sm"
                          classNamePrefix="react-select"
                        />
                      </div>
                      <div className="col-span-3">
                        <label className="text-xs text-gray-600 mb-1 block">الكمية</label>
                        <input
                          type="number"
                          value={item.qty || ''}
                          onChange={(e) => updateItem(index, 'qty', e.target.value || 0)}
                          placeholder="Quantity"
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
                      supplierIds: [],
                      items: [{ productId: "", qty: 0, unitPrice: 0 }]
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

      {/* Detail Modal - Enhanced with Supplier Responses */}
      {selectedQuotation && selectedRFQ && (
        <div className="fixed inset-0 bg-black bg-opacity-50 flex items-center justify-center z-50 p-4" dir="rtl">
          <div className="bg-white rounded-2xl max-w-5xl w-full max-h-[90vh] overflow-y-auto">
            <div className="sticky top-0 bg-white border-b border-gray-200 p-6 z-10">
              <div className="flex items-center justify-between">
                <div>
                  <h2 className="text-xl font-bold text-gray-900 mb-1">تفاصيل طلب عرض السعر</h2>
                  <p className="text-gray-600">{selectedQuotation.id}</p>
                </div>
                <button
                  onClick={() => { setSelectedQuotation(null); setSelectedRFQ(null); }}
                  className="text-gray-500 hover:text-gray-700 text-2xl w-10 h-10 flex items-center justify-center rounded-full hover:bg-gray-100"
                >
                  ×
                </button>
              </div>
            </div>

            <div className="p-6 space-y-6">
              {/* RFQ Header Info */}
              <div className="grid grid-cols-2 md:grid-cols-4 gap-4">
                <div className="bg-gray-50 rounded-lg p-4">
                  <div className="text-sm text-gray-500 mb-1">الحالة</div>
                  <div className={`inline-flex px-3 py-1 rounded-full text-sm ${
                    selectedRFQ.status === 'CONVERTED' ? 'bg-green-100 text-green-800' :
                    selectedRFQ.status === 'QUOTED' ? 'bg-purple-100 text-purple-800' :
                    'bg-yellow-100 text-yellow-800'
                  }`}>
                    {selectedRFQ.statusArabic || selectedQuotation.statusText}
                  </div>
                </div>
                <div className="bg-gray-50 rounded-lg p-4">
                  <div className="text-sm text-gray-500 mb-1">تاريخ الإنشاء</div>
                  <div className="font-medium text-gray-900">{selectedQuotation.sentDate}</div>
                </div>
                <div className="bg-gray-50 rounded-lg p-4">
                  <div className="text-sm text-gray-500 mb-1">عدد الأصناف</div>
                  <div className="font-medium text-gray-900">{selectedRFQ.items?.length || 0} صنف</div>
                </div>
                <div className="bg-gray-50 rounded-lg p-4">
                  <div className="text-sm text-gray-500 mb-1">الردود المستلمة</div>
                  <div className="font-medium text-blue-600">
                    {selectedRFQ.suppliersInvited != null
                      ? `${selectedRFQ.responsesReceived || 0} / ${selectedRFQ.suppliersInvited}`
                      : (selectedRFQ.responsesReceived || 0)}
                  </div>
                </div>
              </div>

              {/* Requested Items Section */}
              <div className="border rounded-xl overflow-hidden">
                <div className="bg-gray-50 px-4 py-3 border-b">
                  <h3 className="font-semibold text-gray-900 flex items-center gap-2">
                    <Package className="w-5 h-5" />
                    الأصناف المطلوبة
                  </h3>
                </div>
                <div className="divide-y">
                  {selectedRFQ.items?.map((item, index) => (
                    <div key={index} className="p-4 flex items-center justify-between hover:bg-gray-50">
                      <div>
                        <div className="font-medium text-gray-900">{item.productName || 'منتج غير معروف'}</div>
                        {item.productSku && (
                          <div className="text-sm text-gray-500">SKU: {item.productSku}</div>
                        )}
                      </div>
                      <div className="bg-blue-100 text-blue-800 px-3 py-1 rounded-full text-sm font-medium">
                        {item.qty} وحدة
                      </div>
                    </div>
                  ))}
                  {(!selectedRFQ.items || selectedRFQ.items.length === 0) && (
                    <div className="p-8 text-center text-gray-500">
                      لا توجد أصناف مطلوبة
                    </div>
                  )}
                </div>
              </div>

              {/* Supplier Responses Section */}
              <div className="border rounded-xl overflow-hidden">
                <div className="bg-purple-50 px-4 py-3 border-b">
                  <h3 className="font-semibold text-gray-900 flex items-center gap-2">
                    <FileText className="w-5 h-5 text-purple-600" />
                    ردود الموردين ({selectedRFQ.supplierResponses?.length || 0})
                  </h3>
                </div>
                
                {selectedRFQ.supplierResponses && selectedRFQ.supplierResponses.length > 0 ? (
                  <div className="divide-y">
                    {selectedRFQ.supplierResponses.map((response) => (
                      <div key={response.quotationId} className="border-b last:border-b-0">
                        {/* Response Header - Clickable */}
                        <button
                          onClick={() => toggleResponseExpansion(response.quotationId)}
                          className="w-full p-4 flex items-center justify-between hover:bg-gray-50 transition-colors"
                        >
                          <div className="flex items-center gap-4">
                            {response.status === 'EXTRACTED_SUCCESS' ? (
                              <FileCheck className="w-8 h-8 text-green-600" />
                            ) : response.status === 'EXTRACTED_FAILED' ? (
                              <FileX className="w-8 h-8 text-red-600" />
                            ) : (
                              <FileText className="w-8 h-8 text-gray-400" />
                            )}
                            <div className="text-right">
                              <div className="font-semibold text-gray-900">{response.supplierName}</div>
                              <div className={`text-sm ${
                                response.status === 'EXTRACTED_SUCCESS' ? 'text-green-600' :
                                response.status === 'EXTRACTED_FAILED' ? 'text-red-600' :
                                'text-gray-500'
                              }`}>
                                {response.statusArabic || response.status}
                              </div>
                            </div>
                          </div>
                          <div className="flex items-center gap-4">
                            {response.grandTotal && response.grandTotal > 0 && (
                              <div className="text-left">
                                <div className="text-sm text-gray-500">الإجمالي</div>
                                <div className="font-bold text-gray-900">
                                  {response.grandTotal.toLocaleString('ar-EG')} {response.currency || 'ج.م'}
                                </div>
                              </div>
                            )}
                            {expandedResponses.has(response.quotationId) ? (
                              <ChevronUp className="w-5 h-5 text-gray-400" />
                            ) : (
                              <ChevronDown className="w-5 h-5 text-gray-400" />
                            )}
                          </div>
                        </button>
                        
                        {/* Response Details - Expandable */}
                        {expandedResponses.has(response.quotationId) && (
                          <div className="px-4 pb-4 bg-gray-50">
                            {/* Summary */}
                            <div className="grid grid-cols-2 md:grid-cols-4 gap-3 mb-4">
                              {response.quotationDate && (
                                <div className="bg-white rounded-lg p-3">
                                  <div className="text-xs text-gray-500">تاريخ العرض</div>
                                  <div className="font-medium">{new Date(response.quotationDate).toLocaleDateString('ar-EG')}</div>
                                </div>
                              )}
                              {response.deliveryLeadTimeDays && (
                                <div className="bg-white rounded-lg p-3">
                                  <div className="text-xs text-gray-500 flex items-center gap-1">
                                    <Truck className="w-3 h-3" /> مدة التسليم
                                  </div>
                                  <div className="font-medium">{response.deliveryLeadTimeDays} يوم</div>
                                </div>
                              )}
                              {response.subtotal && (
                                <div className="bg-white rounded-lg p-3">
                                  <div className="text-xs text-gray-500">المجموع الفرعي</div>
                                  <div className="font-medium">{response.subtotal.toLocaleString('ar-EG')}</div>
                                </div>
                              )}
                              {response.tax && (
                                <div className="bg-white rounded-lg p-3">
                                  <div className="text-xs text-gray-500">الضريبة</div>
                                  <div className="font-medium">{response.tax.toLocaleString('ar-EG')}</div>
                                </div>
                              )}
                            </div>
                            
                            {/* Items Table */}
                            {response.items && response.items.length > 0 && (
                              <div className="bg-white rounded-lg overflow-hidden">
                                <table className="w-full text-sm">
                                  <thead className="bg-gray-100">
                                    <tr>
                                      <th className="text-right px-3 py-2">المنتج</th>
                                      <th className="text-right px-3 py-2">الكمية</th>
                                      <th className="text-right px-3 py-2">سعر الوحدة</th>
                                      <th className="text-right px-3 py-2">الإجمالي</th>
                                    </tr>
                                  </thead>
                                  <tbody className="divide-y">
                                    {response.items.map((item, idx) => (
                                      <tr key={idx} className="hover:bg-gray-50">
                                        <td className="px-3 py-2">
                                          <div className="font-medium">{item.productName}</div>
                                          {item.productSku && (
                                            <div className="text-xs text-gray-500">{item.productSku}</div>
                                          )}
                                        </td>
                                        <td className="px-3 py-2">{item.quantity}</td>
                                        <td className="px-3 py-2">{item.unitPrice?.toLocaleString('ar-EG')}</td>
                                        <td className="px-3 py-2 font-medium">{item.totalPrice?.toLocaleString('ar-EG')}</td>
                                      </tr>
                                    ))}
                                  </tbody>
                                </table>
                              </div>
                            )}
                            
                            {/* Error message for failed extractions */}
                            {response.status === 'EXTRACTED_FAILED' && response.extractionError && (
                              <div className="mt-3 p-3 bg-red-50 border border-red-200 rounded-lg">
                                <div className="text-sm text-red-700">
                                  <strong>خطأ في الاستخراج:</strong> {response.extractionError}
                                </div>
                              </div>
                            )}
                          </div>
                        )}
                      </div>
                    ))}
                  </div>
                ) : (
                  <div className="p-8 text-center">
                    <FileText className="w-12 h-12 text-gray-300 mx-auto mb-3" />
                    <p className="text-gray-500 mb-2">لا توجد ردود موردين حتى الآن</p>
                    <p className="text-sm text-gray-400">قم برفع ملفات PDF لعروض أسعار الموردين</p>
                  </div>
                )}
              </div>

              {/* Actions */}
              <div className="flex gap-3 pt-4 border-t">
                <button
                  onClick={() => { setUploadingRFQId(selectedRFQ.rfqId); }}
                  className="flex-1 px-4 py-3 bg-purple-600 text-white rounded-lg hover:bg-purple-700 transition-colors flex items-center justify-center gap-2"
                >
                  <Upload className="w-5 h-5" />
                  رفع عرض سعر جديد
                </button>
                <button
                  onClick={() => handleRunRecommendation(selectedRFQ.rfqId)}
                  disabled={recommendingRFQId === selectedRFQ.rfqId || (selectedRFQ.responsesReceived || 0) <= 0}
                  className="flex-1 px-4 py-3 bg-indigo-600 text-white rounded-lg hover:bg-indigo-700 transition-colors disabled:opacity-60 flex items-center justify-center gap-2"
                >
                  {recommendingRFQId === selectedRFQ.rfqId ? (
                    <Loader2 className="w-5 h-5 animate-spin" />
                  ) : (
                    <Brain className="w-5 h-5" />
                  )}
                  تشغيل التوصية
                </button>
                {selectedRFQ.canConvertToPO && (
                  <button
                    onClick={() => { handleConvertToPO(selectedRFQ.rfqId); setSelectedQuotation(null); setSelectedRFQ(null); }}
                    className="flex-1 px-4 py-3 bg-green-600 text-white rounded-lg hover:bg-green-700 transition-colors flex items-center justify-center gap-2"
                  >
                    <CheckCircle className="w-5 h-5" />
                    تحويل إلى أمر شراء
                  </button>
                )}
              </div>

              {/* Recommendation details */}
              {recommendations[selectedRFQ.rfqId] && (
                <div className="border rounded-xl overflow-hidden">
                  <div className="bg-indigo-50 px-4 py-3 border-b">
                    <h3 className="font-semibold text-indigo-900 flex items-center gap-2 flex-wrap">
                      <Sparkles className="w-5 h-5" />
                      نتيجة توصية الذكاء الاصطناعي
                      {recommendations[selectedRFQ.rfqId].aiMode === 'fallback-heuristic' && (
                        <span className="text-xs px-2 py-0.5 rounded-full bg-amber-100 text-amber-800 border border-amber-300">
                          وضع احتياطي (الأقل سعراً)
                        </span>
                      )}
                      {recommendations[selectedRFQ.rfqId].aiMode === 'ai' && (
                        <span className="text-xs px-2 py-0.5 rounded-full bg-emerald-100 text-emerald-800 border border-emerald-300">
                          نموذج الذكاء الاصطناعي
                        </span>
                      )}
                    </h3>
                  </div>
                  <div className="p-4 space-y-3">
                    <div className="grid grid-cols-1 md:grid-cols-3 gap-3 text-sm">
                      <div className="bg-gray-50 rounded-lg p-3">
                        <div className="text-gray-500">التكلفة الإجمالية</div>
                        <div className="font-semibold text-gray-900">
                          {recommendations[selectedRFQ.rfqId].summary?.totalCost?.toLocaleString('ar-EG') || '—'}
                        </div>
                      </div>
                      <div className="bg-gray-50 rounded-lg p-3">
                        <div className="text-gray-500">متوسط الأداء</div>
                        <div className="font-semibold text-gray-900">
                          {recommendations[selectedRFQ.rfqId].summary?.avgPerformanceScore?.toFixed?.(4) || '—'}
                        </div>
                      </div>
                      <div className="bg-gray-50 rounded-lg p-3">
                        <div className="text-gray-500">عدد الموردين المستخدمين</div>
                        <div className="font-semibold text-gray-900">
                          {recommendations[selectedRFQ.rfqId].summary?.usedSuppliersCount ?? '—'}
                        </div>
                      </div>
                    </div>

                    <div className="text-sm text-gray-700">
                      <span className="font-medium">الموردون الموصى بهم:</span>{' '}
                      {recommendations[selectedRFQ.rfqId].recommendedSuppliers?.map((supplier) => supplier.name).join('، ') || '—'}
                    </div>

                    {recommendations[selectedRFQ.rfqId].allocations?.length > 0 && (
                      <div className="bg-white rounded-lg border overflow-hidden">
                        <table className="w-full text-sm">
                          <thead className="bg-gray-100">
                            <tr>
                              <th className="text-right px-3 py-2">المنتج</th>
                              <th className="text-right px-3 py-2">المورد</th>
                              <th className="text-right px-3 py-2">الكمية</th>
                              <th className="text-right px-3 py-2">سعر الوحدة</th>
                              <th className="text-right px-3 py-2">مدة التسليم</th>
                              <th className="text-right px-3 py-2">تقييم الأداء</th>
                              <th className="text-right px-3 py-2">التكلفة</th>
                            </tr>
                          </thead>
                          <tbody className="divide-y">
                            {recommendations[selectedRFQ.rfqId].allocations.map((allocation, index) => (
                              <tr key={`${allocation.productId}-${allocation.supplier}-${index}`}>
                                <td className="px-3 py-2">{allocation.productId}</td>
                                <td className="px-3 py-2">{allocation.supplier}</td>
                                <td className="px-3 py-2">{allocation.quantity}</td>
                                <td className="px-3 py-2">{allocation.unitPrice?.toLocaleString('ar-EG')} ج.م</td>
                                <td className="px-3 py-2 text-indigo-600 font-medium">
                                  {allocation.predictedLeadTime ? `${allocation.predictedLeadTime.toFixed(1)} أيام` : '—'}
                                </td>
                                <td className="px-3 py-2 text-purple-600 font-semibold">
                                  {allocation.performanceScore ? allocation.performanceScore.toFixed(4) : '—'}
                                </td>
                                <td className="px-3 py-2 font-bold text-gray-900">{allocation.cost?.toLocaleString('ar-EG')} ج.م</td>
                              </tr>
                            ))}
                          </tbody>
                        </table>
                      </div>
                    )}
                  </div>
                </div>
              )}

              {recommendationErrors[selectedRFQ.rfqId] && (
                <div className="text-sm text-red-700 bg-red-50 border border-red-200 rounded-lg p-3">
                  {recommendationErrors[selectedRFQ.rfqId]}
                </div>
              )}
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

      {/* Manual Entry Modal */}
      {manualEntryRFQId && (
        <RFQManualEntryModal
          rfqId={manualEntryRFQId}
          isOpen={true}
          onClose={() => setManualEntryRFQId(null)}
          onSuccess={fetchRFQs}
          supplierOptions={supplierOptions}
          initialItems={
            rfqs.find((r) => r.rfqId === manualEntryRFQId)?.items.map((i) => ({
              productName: i.productName,
              qty: i.qty,
            })) || []
          }
        />
      )}
    </div>
  );
}
