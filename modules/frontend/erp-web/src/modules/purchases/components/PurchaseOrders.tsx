import { useState, useEffect } from 'react';
import { ShoppingCart, FileText, Truck, AlertCircle, CheckCircle, Clock, Loader2 } from 'lucide-react';
import { purchaseOrderAPI, rfqAPI, supplierAPI, PO, RFQ, Supplier } from '../services/api';
import { toast } from 'sonner';
import { Plus, X, Trash2 } from 'lucide-react';

export function PurchaseOrders() {
  const [selectedOrder, setSelectedOrder] = useState<any>(null);
  const [filterStatus, setFilterStatus] = useState('all');
  const [orders, setOrders] = useState<any[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  // New PO Modal State
  const [showCreateModal, setShowCreateModal] = useState(false);
  const [suppliers, setSuppliers] = useState<Supplier[]>([]);
  const [newPO, setNewPO] = useState({
    supplierId: undefined as number | undefined,
    expectedDate: '',
    items: [{ productId: 0, qty: 0, unitPrice: 0 }],
    warehouse: '',
    paymentTerms: '',
    notes: ''
  });

  useEffect(() => {
    fetchPurchaseOrders();
    fetchSuppliers();
  }, []);

  const fetchSuppliers = async () => {
    try {
      const data = await supplierAPI.getAll();
      setSuppliers(data);
    } catch (err) {
      console.error("Failed to fetch suppliers", err);
    }
  };

  const handleCreatePO = async () => {
    try {
      setLoading(true);
      // Validate items
      const validItems = newPO.items.filter(item => item.productId > 0 && item.qty > 0);
      if (validItems.length === 0) {
        toast.error("يجب إضافة منتج واحد على الأقل");
        setLoading(false);
        return;
      }

      await purchaseOrderAPI.create({
        supplierId: newPO.supplierId,
        expectedDate: newPO.expectedDate,
        items: validItems,
        warehouse: newPO.warehouse,
        paymentTerms: newPO.paymentTerms,
        notes: newPO.notes
      });

      toast.success("تم إنشاء أمر الشراء بنجاح");
      setShowCreateModal(false);
      setNewPO({
        supplierId: undefined,
        expectedDate: '',
        items: [{ productId: 0, qty: 0, unitPrice: 0 }],
        warehouse: '',
        paymentTerms: '',
        notes: ''
      });
      fetchPurchaseOrders();
    } catch (err: any) {
      toast.error(err?.error || "فشل في إنشاء أمر الشراء");
      console.error("Error creating PO:", err);
      setLoading(false);
    }
  };

  const addItemRow = () => {
    setNewPO({
      ...newPO,
      items: [...newPO.items, { productId: 0, qty: 0, unitPrice: 0 }]
    });
  };

  const removeItemRow = (index: number) => {
    const newItems = newPO.items.filter((_, i) => i !== index);
    if (newItems.length === 0) {
      newItems.push({ productId: 0, qty: 0, unitPrice: 0 });
    }
    setNewPO({ ...newPO, items: newItems });
  };

  const updateItem = (index: number, field: 'productId' | 'qty' | 'unitPrice', value: number) => {
    const newItems = [...newPO.items];
    newItems[index] = { ...newItems[index], [field]: value };
    setNewPO({ ...newPO, items: newItems });
  };

  const fetchPurchaseOrders = async () => {
    try {
      setLoading(true);
      setError(null);

      // Fetch all purchase orders
      const pos = await purchaseOrderAPI.getAll();

      // For each PO, fetch the related RFQ to get items and supplier info
      const ordersWithDetails = await Promise.all(
        pos.map(async (po) => {
          try {
            const rfq = await rfqAPI.getById(po.rfqId);
            return mapPOToOrder(po, rfq);
          } catch (err) {
            console.error(`Error fetching RFQ ${po.rfqId}:`, err);
            return mapPOToOrder(po, null);
          }
        })
      );

      setOrders(ordersWithDetails);
    } catch (err: any) {
      setError(err?.error || "Failed to fetch purchase orders");
      toast.error("Error loading purchase orders");
      console.error("Error fetching purchase orders:", err);
    } finally {
      setLoading(false);
    }
  };

  const mapPOToOrder = (po: PO, rfq: RFQ | null): any => {
    const items = rfq?.items || [];
    // Prefer total amount from PO if available
    const totalAmount = po.totalAmount || items.reduce((sum, item) => sum + ((item.unitPrice || 0) * item.qty), 0);
    const discount = totalAmount * 0.05; // 5% default discount
    const finalAmount = totalAmount - discount;

    // Map backend status to frontend status
    const statusLower = po.status ? po.status.toLowerCase() : 'pending';
    let statusText = 'قيد الانتظار';
    if (statusLower === 'confirmed') statusText = 'مؤكد';
    if (statusLower === 'asn_received') statusText = 'تم استلام ASN';
    if (statusLower === 'delivered') statusText = 'تم التسليم';

    return {
      id: `PO-${String(po.poId).padStart(4, '0')}`,
      poId: po.poId,
      rfqId: po.rfqId,
      pfqId: po.rfqId ? `RFQ-${po.rfqId}` : 'RFQ-N/A',
      supplier: po.supplierName || rfq?.supplierName || 'Unknown Supplier', // Use PO supplier name first
      items: items.map(item => ({
        name: `Product ${item.productId}`,
        quantity: item.qty,
        unitPrice: item.unitPrice || 0,
        total: (item.unitPrice || 0) * item.qty,
        batch: `BT-${item.productId}`
      })),
      totalAmount,
      discount,
      finalAmount,
      status: statusLower,
      statusText: statusText,
      // Check for valid date before formatting
      createdDate: po.createdDate ? new Date(po.createdDate).toLocaleDateString('ar-EG') : 'N/A',
      confirmedDate: po.createdDate ? new Date(po.createdDate).toLocaleDateString('ar-EG') : 'N/A',
      expectedDelivery: po.expectedDate ? new Date(po.expectedDate).toLocaleDateString('ar-EG') : (po.createdDate ? new Date(new Date(po.createdDate).getTime() + 4 * 24 * 60 * 60 * 1000).toLocaleDateString('ar-EG') : 'N/A'),
      warehouse: po.warehouse || 'المخزن الرئيسي',
      procurementOfficer: `User ${rfq?.userId || '1'}`, // Default to User 1 if missing
      paymentTerms: po.paymentTerms || 'آجل ٣٠ يوم',
      notes: po.notes || ''
    };
  };

  const filteredOrders = orders.filter(order => {
    return filterStatus === 'all' || order.status === filterStatus;
  });

  const getStatusColor = (status: string) => {
    switch (status) {
      case 'pending': return 'bg-yellow-100 text-yellow-800 border-yellow-200';
      case 'confirmed': return 'bg-blue-100 text-blue-800 border-blue-200';
      case 'asn_received': return 'bg-purple-100 text-purple-800 border-purple-200';
      case 'delivered': return 'bg-green-100 text-green-800 border-green-200';
      default: return 'bg-gray-100 text-gray-800 border-gray-200';
    }
  };

  const getStatusIcon = (status: string) => {
    switch (status) {
      case 'pending': return Clock;
      case 'confirmed': return CheckCircle;
      case 'asn_received': return Truck;
      case 'delivered': return CheckCircle;
      default: return FileText;
    }
  };

  if (loading && orders.length === 0) {
    return (
      <div className="space-y-6">
        <div className="flex items-center justify-between">
          <div>
            <h1 className="text-gray-900 mb-2">أوامر الشراء</h1>
            <p className="text-gray-600">إدارة أوامر الشراء وتتبع حالة التسليم</p>
          </div>
        </div>
        <div className="flex flex-col items-center justify-center gap-4 p-12 bg-white rounded-xl">
          <Loader2 className="w-8 h-8 animate-spin text-blue-600" />
          <p className="text-gray-600">Loading purchase orders...</p>
        </div>
      </div>
    );
  }

  if (error && orders.length === 0) {
    return (
      <div className="space-y-6">
        <div className="flex items-center justify-between">
          <div>
            <h1 className="text-gray-900 mb-2">أوامر الشراء</h1>
            <p className="text-gray-600">إدارة أوامر الشراء وتتبع حالة التسليم</p>
          </div>
        </div>
        <div className="flex flex-col items-center justify-center gap-4 p-12 bg-white rounded-xl">
          <AlertCircle className="w-8 h-8 text-red-600" />
          <p className="text-red-600">{error}</p>
          <button
            onClick={fetchPurchaseOrders}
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
          <h1 className="text-gray-900 mb-2">أوامر الشراء</h1>
          <p className="text-gray-600">إدارة أوامر الشراء وتتبع حالة التسليم</p>
        </div>
        <button
          onClick={() => {
            setShowCreateModal(true);
            setNewPO({
              supplierId: undefined,
              expectedDate: '',
              items: [{ productId: 0, qty: 0, unitPrice: 0 }]
            });
          }}
          className="flex items-center gap-2 px-6 py-3 bg-blue-600 text-white rounded-xl hover:bg-blue-700 transition-colors shadow-lg"
        >
          <span>أمر شراء جديد</span>
          <Plus className="w-5 h-5" />
        </button>
      </div>

      {/* Info Banner */}
      <div className="bg-gradient-to-r from-green-50 to-blue-50 border border-green-200 rounded-xl p-4">
        <div className="flex items-start gap-3">
          <ShoppingCart className="w-5 h-5 text-green-600 flex-shrink-0 mt-0.5" />
          <div>
            <p className="text-green-900 font-medium mb-1">دورة حياة أمر الشراء</p>
            <div className="text-green-700 text-sm space-y-1">
              <p>١. <strong>الإنشاء:</strong> يتم إنشاء أمر الشراء بعد اختيار المورد الفائز بالعرض</p>
              <p>٢. <strong>التأكيد:</strong> المورد يؤكد الأمر ويحدد موعد التسليم المتوقع</p>
              <p>٣. <strong>إشعار الشحن (ASN):</strong> المورد يرسل إشعار بالشحن قبل الوصول</p>
              <p>٤. <strong>التسليم:</strong> استلام البضائع والفحص والتحقق من المطابقة</p>
            </div>
          </div>
        </div>
      </div>

      {/* Status Filter */}
      <div className="bg-white rounded-xl p-4 shadow-lg">
        <div className="flex gap-2 overflow-x-auto">
          <button
            onClick={() => setFilterStatus('all')}
            className={`px-4 py-2 rounded-lg whitespace-nowrap transition-colors ${filterStatus === 'all' ? 'bg-blue-600 text-white' : 'bg-gray-100 text-gray-700 hover:bg-gray-200'
              }`}
          >
            الكل ({orders.length})
          </button>
          <button
            onClick={() => setFilterStatus('pending')}
            className={`px-4 py-2 rounded-lg whitespace-nowrap transition-colors ${filterStatus === 'pending' ? 'bg-yellow-600 text-white' : 'bg-gray-100 text-gray-700 hover:bg-gray-200'
              }`}
          >
            في الانتظار ({orders.filter(o => o.status === 'pending').length})
          </button>
          <button
            onClick={() => setFilterStatus('confirmed')}
            className={`px-4 py-2 rounded-lg whitespace-nowrap transition-colors ${filterStatus === 'confirmed' ? 'bg-blue-600 text-white' : 'bg-gray-100 text-gray-700 hover:bg-gray-200'
              }`}
          >
            مؤكد ({orders.filter(o => o.status === 'confirmed').length})
          </button>
        </div>
      </div>

      {/* Orders List */}
      <div className="space-y-4">
        {filteredOrders.length === 0 ? (
          <div className="bg-white rounded-xl p-12 text-center">
            <p className="text-gray-500">No purchase orders found</p>
          </div>
        ) : (
          filteredOrders.map((order) => {
            return (
              <div key={order.id} className="bg-white rounded-xl shadow-lg hover:shadow-xl transition-all overflow-hidden border border-gray-200">
                <div className="p-6">
                  <div className="flex items-start justify-between mb-4">
                    <div>
                      <div className="flex items-center gap-3 mb-2">
                        <span className="font-bold text-gray-900 text-lg">{order.id}</span>
                        <span className={`inline-flex px-3 py-1 rounded-full text-xs border ${getStatusColor(order.status)}`}>
                          {order.statusText}
                        </span>
                      </div>
                      <div className="text-sm text-gray-600 space-y-1">
                        <div>RFQ: <span className="font-medium text-gray-900">{order.pfqId}</span></div>
                        <div>المورد: <span className="font-medium text-gray-900">{order.supplier}</span></div>
                        <div>المسؤول: <span className="font-medium text-gray-900">{order.procurementOfficer}</span></div>
                      </div>
                    </div>
                    <div className="text-left">
                      <div className="text-sm text-gray-600 mb-1">المبلغ الإجمالي</div>
                      <div className="text-2xl font-bold text-green-600">{order.finalAmount.toLocaleString()} ج.م</div>
                    </div>
                  </div>

                  {/* Items */}
                  {order.items.length > 0 && (
                    <div className="bg-gray-50 rounded-lg p-4 mb-4">
                      <div className="font-medium text-gray-900 mb-2">الأصناف ({order.items.length}):</div>
                      <div className="space-y-1">
                        {order.items.map((item: any, index: number) => (
                          <div key={index} className="text-sm text-gray-700">
                            • {item.name} - {item.quantity} × {item.unitPrice.toLocaleString()} ج.م = {item.total.toLocaleString()} ج.م
                          </div>
                        ))}
                      </div>
                    </div>
                  )}

                  {/* Timeline */}
                  <div className="grid grid-cols-2 md:grid-cols-3 gap-3 mb-4">
                    <div className="bg-gray-50 rounded-lg p-3">
                      <div className="text-xs text-gray-600 mb-1">تاريخ الإنشاء</div>
                      <div className="text-sm font-medium text-gray-900">{order.createdDate}</div>
                    </div>
                    <div className="bg-blue-50 rounded-lg p-3">
                      <div className="text-xs text-blue-700 mb-1">التسليم المتوقع</div>
                      <div className="text-sm font-medium text-blue-900">{order.expectedDelivery}</div>
                    </div>
                  </div>

                  {/* Actions */}
                  <div className="flex gap-2">
                    <button
                      onClick={() => setSelectedOrder(order)}
                      className="flex-1 px-4 py-2 bg-blue-600 text-white rounded-lg hover:bg-blue-700 transition-colors"
                    >
                      عرض التفاصيل الكاملة
                    </button>
                    <button
                      onClick={async (e) => {
                        e.stopPropagation();
                        if (confirm('هل أنت متأكد من حذف أمر الشراء هذا؟')) {
                          try {
                            await purchaseOrderAPI.delete(order.poId);
                            toast.success('تم حذف أمر الشراء بنجاح');
                            fetchPurchaseOrders();
                          } catch (error) {
                            console.error("Error deleting PO", error);
                            toast.error('فشل حذف أمر الشراء');
                          }
                        }
                      }}
                      className="px-4 py-2 bg-red-100 text-red-600 rounded-lg hover:bg-red-200 transition-colors"
                    >
                      <Trash2 className="w-5 h-5" />
                    </button>
                  </div>
                </div>
              </div>
            );
          })
        )}
      </div>

      {/* Detail Modal */}
      {selectedOrder && (
        <div className="fixed inset-0 bg-black bg-opacity-50 flex items-center justify-center z-50 p-4">
          <div className="bg-white rounded-2xl max-w-5xl w-full max-h-[90vh] overflow-y-auto">
            <div className="sticky top-0 bg-white border-b border-gray-200 p-6 flex items-center justify-between">
              <div>
                <h2 className="text-gray-900 mb-1">تفاصيل أمر الشراء</h2>
                <p className="text-gray-600">{selectedOrder.id}</p>
              </div>
              <button
                onClick={() => setSelectedOrder(null)}
                className="text-gray-500 hover:text-gray-700 text-2xl"
              >
                ×
              </button>
            </div>

            <div className="p-6 space-y-6">
              <div className="grid grid-cols-2 gap-4">
                <div className="bg-gray-50 rounded-lg p-4">
                  <div className="text-sm text-gray-600 mb-1">المورد</div>
                  <div className="font-medium text-gray-900">{selectedOrder.supplier}</div>
                </div>
                <div className="bg-gray-50 rounded-lg p-4">
                  <div className="text-sm text-gray-600 mb-1">المسؤول</div>
                  <div className="font-medium text-gray-900">{selectedOrder.procurementOfficer}</div>
                </div>
              </div>

              {/* Items Table */}
              <div>
                <h3 className="text-gray-900 mb-4">الأصناف المطلوبة</h3>
                <div className="border border-gray-200 rounded-xl overflow-hidden">
                  <table className="w-full">
                    <thead className="bg-gray-50">
                      <tr>
                        <th className="px-4 py-3 text-right text-gray-700">الصنف</th>
                        <th className="px-4 py-3 text-right text-gray-700">الكمية</th>
                        <th className="px-4 py-3 text-right text-gray-700">سعر الوحدة</th>
                        <th className="px-4 py-3 text-right text-gray-700">الإجمالي</th>
                      </tr>
                    </thead>
                    <tbody className="divide-y divide-gray-200">
                      {selectedOrder.items.map((item: any, index: number) => (
                        <tr key={index} className="hover:bg-gray-50">
                          <td className="px-4 py-3 font-medium text-gray-900">{item.name}</td>
                          <td className="px-4 py-3 text-gray-600">{item.quantity}</td>
                          <td className="px-4 py-3 text-gray-600">{item.unitPrice.toLocaleString()} ج.م</td>
                          <td className="px-4 py-3 text-gray-600">{item.total.toLocaleString()} ج.م</td>
                        </tr>
                      ))}
                    </tbody>
                    <tfoot className="bg-gray-50">
                      <tr>
                        <td colSpan={3} className="px-4 py-3 text-right font-medium text-gray-900">الإجمالي:</td>
                        <td className="px-4 py-3 font-bold text-green-600">{selectedOrder.finalAmount.toLocaleString()} ج.م</td>
                      </tr>
                    </tfoot>
                  </table>
                </div>
              </div>
            </div>
          </div>
        </div>
      )}
      {/* Create PO Modal */}
      {showCreateModal && (
        <div className="fixed inset-0 bg-black bg-opacity-50 flex items-center justify-center z-50 p-4">
          <div className="bg-white rounded-2xl max-w-2xl w-full max-h-[90vh] overflow-y-auto">
            <div className="sticky top-0 bg-white border-b border-gray-200 p-6">
              <div className="flex items-center justify-between">
                <div>
                  <h2 className="text-gray-900 mb-1">أمر شراء جديد</h2>
                </div>
                <button
                  onClick={() => setShowCreateModal(false)}
                  className="text-gray-500 hover:text-gray-700 text-2xl"
                >
                  ×
                </button>
              </div>
            </div>

            <div className="p-6 space-y-6">
              <div className="space-y-4">
                <div className="grid grid-cols-2 gap-4">
                  <div className="space-y-2">
                    <label className="text-gray-700">المورد (Supplier):</label>
                    <select
                      value={newPO.supplierId || ''}
                      onChange={(e) => setNewPO({ ...newPO, supplierId: e.target.value ? parseInt(e.target.value) : undefined })}
                      className="w-full px-4 py-2 border border-gray-300 rounded-lg focus:outline-none focus:border-blue-500"
                    >
                      <option value="">اختر مورد...</option>
                      {suppliers.map(supplier => (
                        <option key={supplier.id} value={supplier.id}>
                          {supplier.supplierName}
                        </option>
                      ))}
                    </select>
                  </div>

                  <div className="space-y-2">
                    <label className="text-gray-700">تاريخ التسليم المتوقع:</label>
                    <input
                      type="date"
                      value={newPO.expectedDate}
                      onChange={(e) => setNewPO({ ...newPO, expectedDate: e.target.value })}
                      className="w-full px-4 py-2 border border-gray-300 rounded-lg focus:outline-none focus:border-blue-500"
                    />
                  </div>
                </div>

                <div className="grid grid-cols-3 gap-4">
                  <div className="space-y-2">
                    <label className="text-gray-700">المستودع:</label>
                    <input
                      type="text"
                      placeholder="المخزن الرئيسي"
                      value={(newPO as any).warehouse || ''}
                      onChange={(e) => setNewPO({ ...newPO, warehouse: e.target.value } as any)}
                      className="w-full px-4 py-2 border border-gray-300 rounded-lg focus:outline-none focus:border-blue-500"
                    />
                  </div>
                  <div className="space-y-2">
                    <label className="text-gray-700">شروط الدفع:</label>
                    <input
                      type="text"
                      placeholder="آجل 30 يوم"
                      value={(newPO as any).paymentTerms || ''}
                      onChange={(e) => setNewPO({ ...newPO, paymentTerms: e.target.value } as any)}
                      className="w-full px-4 py-2 border border-gray-300 rounded-lg focus:outline-none focus:border-blue-500"
                    />
                  </div>
                  <div className="space-y-2">
                    <label className="text-gray-700">ملاحظات:</label>
                    <input
                      type="text"
                      placeholder="ملاحظات إضافية"
                      value={(newPO as any).notes || ''}
                      onChange={(e) => setNewPO({ ...newPO, notes: e.target.value } as any)}
                      className="w-full px-4 py-2 border border-gray-300 rounded-lg focus:outline-none focus:border-blue-500"
                    />
                  </div>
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
                  {newPO.items.map((item, index) => (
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
                        <label className="text-xs text-gray-600 mb-1 block">السعر</label>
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
                        {newPO.items.length > 1 && (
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
                  onClick={handleCreatePO}
                  disabled={loading}
                  className="flex-1 px-4 py-2 bg-blue-600 text-white rounded-lg hover:bg-blue-700 transition-colors disabled:opacity-50"
                >
                  {loading ? <Loader2 className="w-5 h-5 animate-spin mx-auto" /> : "إنشاء أمر شراء"}
                </button>
                <button
                  onClick={() => setShowCreateModal(false)}
                  className="px-4 py-2 bg-gray-200 text-gray-700 rounded-lg hover:bg-gray-300 transition-colors"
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
