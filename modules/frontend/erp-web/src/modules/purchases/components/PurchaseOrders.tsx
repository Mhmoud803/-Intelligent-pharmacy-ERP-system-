import { useState, useEffect } from 'react';
import { ShoppingCart, FileText, Truck, AlertCircle, CheckCircle, Clock, DollarSign, Loader2 } from 'lucide-react';
import { purchaseOrderAPI, rfqAPI, PO, RFQ } from '../services/api';
import { toast } from 'sonner';

export function PurchaseOrders() {
  const [selectedOrder, setSelectedOrder] = useState<any>(null);
  const [filterStatus, setFilterStatus] = useState('all');
  const [orders, setOrders] = useState<any[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    fetchPurchaseOrders();
  }, []);

  const fetchPurchaseOrders = async () => {
    try {
      setLoading(true);
      setError(null);
      
      // Fetch all purchase orders
      const pos = await purchaseOrderAPI.getAll();
      console.log("Fetched purchase orders:", pos);
      
      if (!Array.isArray(pos) || pos.length === 0) {
        setOrders([]);
        return;
      }
      
      // For each PO, fetch the related RFQ to get items and supplier info
      const ordersWithDetails = await Promise.all(
        pos.map(async (po) => {
          try {
            if (po.rfqId) {
              const rfq = await rfqAPI.getById(po.rfqId);
              return mapPOToOrder(po, rfq);
            } else {
              return mapPOToOrder(po, null);
            }
          } catch (err) {
            console.error(`Error fetching RFQ ${po.rfqId}:`, err);
            return mapPOToOrder(po, null);
          }
        })
      );
      
      setOrders(ordersWithDetails);
    } catch (err: any) {
      console.error("Error fetching purchase orders:", err);
      const errorMessage = err?.error || err?.message || "Failed to fetch purchase orders";
      setError(errorMessage);
      toast.error(errorMessage);
      setOrders([]); // Set empty array on error
    } finally {
      setLoading(false);
    }
  };

  const mapPOToOrder = (po: PO, rfq: RFQ | null): any => {
    // Use PO items first (new enriched data), fallback to RFQ items
    const poItems = po.items || [];
    const rfqItems = rfq?.items || [];
    
    // Use PO's grandTotal or totalAmount, fallback to calculated total
    const grandTotal = po.grandTotal || po.totalAmount || 0;
    const discount = grandTotal * 0.05; // 5% default discount
    const finalAmount = grandTotal - discount;

    // Use orderDate or createdDate for date fields
    const orderDate = po.orderDate || po.createdDate || new Date().toISOString().split('T')[0];
    const orderDateObj = new Date(orderDate);
    const expectedDate = po.expectedDate ? new Date(po.expectedDate) : new Date(orderDateObj.getTime() + 15 * 24 * 60 * 60 * 1000);

    // Map items: prefer PO items with product details, fallback to RFQ items
    let mappedItems;
    if (poItems.length > 0) {
      // Use PO items (have product names from backend)
      mappedItems = poItems.map(item => ({
        name: item.productName || `Product ${item.productId || 'N/A'}`,
        sku: item.productSku || '',
        quantity: item.quantity || 0,
        unitPrice: item.unitPrice || 0,
        total: item.lineTotal || (item.unitPrice || 0) * (item.quantity || 0),
        batch: `BT-${item.productId || 0}`
      }));
    } else if (rfqItems.length > 0) {
      // Fallback to RFQ items
      mappedItems = rfqItems.map(item => ({
        name: item.productName || `Product ${item.productId}`,
        sku: item.productSku || '',
        quantity: item.qty,
        unitPrice: item.unitPrice || 0,
        total: (item.unitPrice || 0) * item.qty,
        batch: `BT-${item.productId}`
      }));
    } else {
      mappedItems = [{
        name: 'لا توجد أصناف',
        sku: '',
        quantity: 0,
        unitPrice: 0,
        total: 0,
        batch: 'N/A'
      }];
    }

    return {
      id: po.poNumber || `PO-${String(po.poId).padStart(4, '0')}`,
      poId: po.poId,
      rfqId: po.rfqId,
      pfqId: po.rfqId ? `RFQ-${po.rfqId}` : 'لا يوجد',
      supplier: po.supplierName || rfq?.supplierName || 'غير محدد',
      items: mappedItems,
      totalAmount: grandTotal,
      subtotal: po.subtotal || grandTotal,
      tax: po.tax || 0,
      currency: po.currency || 'EGP',
      discount,
      finalAmount,
      status: po.status?.toLowerCase() === 'approved' || po.status?.toLowerCase() === 'accepted' ? 'approved' : po.status?.toLowerCase() === 'confirmed' ? 'confirmed' : 'pending',
      statusText: po.status === 'APPROVED' || po.status === 'ACCEPTED' ? 'معتمد' : po.status === 'CANCELLED' ? 'ملغي' : 'قيد الانتظار',
      createdDate: orderDateObj.toLocaleString('ar-EG'),
      confirmedDate: orderDateObj.toLocaleString('ar-EG'),
      expectedDelivery: expectedDate.toLocaleString('ar-EG'),
      warehouse: 'مستودع العقدة الشمالية',
      procurementOfficer: po.requestedByName || `User ${rfq?.userId || po.requestedBy || 'N/A'}`,
      paymentTerms: 'آجل ٣٠ يوم',
      notes: ''
    };
  };

  const filteredOrders = orders.filter(order => {
    return filterStatus === 'all' || order.status === filterStatus;
  });

  const getStatusColor = (status: string) => {
    switch (status) {
      case 'pending': return 'bg-yellow-100 text-yellow-800 border-yellow-200';
      case 'confirmed': return 'bg-blue-100 text-blue-800 border-blue-200';
      case 'approved': return 'bg-green-100 text-green-800 border-green-200';
      case 'asn_received': return 'bg-purple-100 text-purple-800 border-purple-200';
      case 'delivered': return 'bg-green-100 text-green-800 border-green-200';
      default: return 'bg-gray-100 text-gray-800 border-gray-200';
    }
  };

  const getStatusIcon = (status: string) => {
    switch (status) {
      case 'pending': return Clock;
      case 'confirmed': return CheckCircle;
      case 'approved': return CheckCircle;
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
            className={`px-4 py-2 rounded-lg whitespace-nowrap transition-colors ${
              filterStatus === 'all' ? 'bg-blue-600 text-white' : 'bg-gray-100 text-gray-700 hover:bg-gray-200'
            }`}
          >
            الكل ({orders.length})
          </button>
          <button
            onClick={() => setFilterStatus('pending')}
            className={`px-4 py-2 rounded-lg whitespace-nowrap transition-colors ${
              filterStatus === 'pending' ? 'bg-yellow-600 text-white' : 'bg-gray-100 text-gray-700 hover:bg-gray-200'
            }`}
          >
            في الانتظار ({orders.filter(o => o.status === 'pending').length})
          </button>
          <button
            onClick={() => setFilterStatus('approved')}
            className={`px-4 py-2 rounded-lg whitespace-nowrap transition-colors ${
              filterStatus === 'approved' ? 'bg-green-600 text-white' : 'bg-gray-100 text-gray-700 hover:bg-gray-200'
            }`}
          >
            معتمد ({orders.filter(o => o.status === 'approved').length})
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
            const StatusIcon = getStatusIcon(order.status);
            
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
                  {order.items.length > 0 && order.items[0].name !== 'لا توجد أصناف' && (
                    <div className="bg-gray-50 rounded-lg p-4 mb-4">
                      <div className="font-medium text-gray-900 mb-2">الأصناف ({order.items.length}):</div>
                      <div className="space-y-1">
                        {order.items.map((item: any, index: number) => (
                          <div key={index} className="text-sm text-gray-700">
                            • {item.name}{item.sku ? ` (${item.sku})` : ''} - {item.quantity} × {Number(item.unitPrice).toLocaleString()} {order.currency} = {Number(item.total).toLocaleString()} {order.currency}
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
                        <th className="px-4 py-3 text-right text-gray-700">SKU</th>
                        <th className="px-4 py-3 text-right text-gray-700">الكمية</th>
                        <th className="px-4 py-3 text-right text-gray-700">سعر الوحدة</th>
                        <th className="px-4 py-3 text-right text-gray-700">الإجمالي</th>
                      </tr>
                    </thead>
                    <tbody className="divide-y divide-gray-200">
                      {selectedOrder.items.map((item: any, index: number) => (
                        <tr key={index} className="hover:bg-gray-50">
                          <td className="px-4 py-3 font-medium text-gray-900">{item.name}</td>
                          <td className="px-4 py-3 text-gray-500 text-sm">{item.sku || '-'}</td>
                          <td className="px-4 py-3 text-gray-600">{item.quantity}</td>
                          <td className="px-4 py-3 text-gray-600">{Number(item.unitPrice).toLocaleString()} {selectedOrder.currency}</td>
                          <td className="px-4 py-3 text-gray-600">{Number(item.total).toLocaleString()} {selectedOrder.currency}</td>
                        </tr>
                      ))}
                    </tbody>
                    <tfoot className="bg-gray-50">
                      <tr>
                        <td colSpan={3} className="px-4 py-3 text-right text-gray-600">المجموع الفرعي:</td>
                        <td colSpan={2} className="px-4 py-3 text-gray-900">{Number(selectedOrder.subtotal).toLocaleString()} {selectedOrder.currency}</td>
                      </tr>
                      {selectedOrder.tax > 0 && (
                        <tr>
                          <td colSpan={3} className="px-4 py-3 text-right text-gray-600">الضريبة:</td>
                          <td colSpan={2} className="px-4 py-3 text-gray-900">{Number(selectedOrder.tax).toLocaleString()} {selectedOrder.currency}</td>
                        </tr>
                      )}
                      <tr>
                        <td colSpan={3} className="px-4 py-3 text-right font-medium text-gray-900">الإجمالي النهائي:</td>
                        <td colSpan={2} className="px-4 py-3 font-bold text-green-600">{Number(selectedOrder.finalAmount).toLocaleString()} {selectedOrder.currency}</td>
                      </tr>
                    </tfoot>
                  </table>
                </div>
              </div>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
