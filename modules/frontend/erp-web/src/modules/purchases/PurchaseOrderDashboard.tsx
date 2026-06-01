import { useState } from 'react';
import { Plus, PackageCheck, X, FileText, CheckCircle2 } from 'lucide-react';

// --- MOCK DATA ---
const MOCK_SUPPLIERS = [
  { id: 1, name: 'الشركة المصرية لتجارة الأدوية' },
  { id: 2, name: 'فارما أوفرسيز' },
  { id: 3, name: 'ابن سينا فارما' }
];

const MOCK_PRODUCTS = [
  { id: 101, name: 'بنادول إكسترا 500 ملجم', price: 25 },
  { id: 102, name: 'أوجمنتين 1 جم', price: 89 },
  { id: 103, name: 'كونجستال أقراص', price: 15 }
];

const INITIAL_POS = [
  { poId: 1, poNumber: 'PO-1001', supplierName: 'فارما أوفرسيز', orderDate: '2026-05-20', totalAmount: 1500, status: 'PENDING' },
  { poId: 2, poNumber: 'PO-1002', supplierName: 'ابن سينا فارما', orderDate: '2026-05-18', totalAmount: 3200, status: 'APPROVED' },
  { poId: 3, poNumber: 'PO-1003', supplierName: 'الشركة المصرية لتجارة الأدوية', orderDate: '2026-05-15', totalAmount: 850, status: 'COMPLETED' }
];

// --- MAIN COMPONENT ---
export default function PurchaseOrderDashboard() {
  const [activeView, setActiveView] = useState<'LIST' | 'CREATE' | 'RECEIVE'>('LIST');
  const [orders, setOrders] = useState(INITIAL_POS);
  const [selectedPO, setSelectedPO] = useState<any>(null);

  // Status Badge Helper
  const getStatusBadge = (status: string) => {
    switch (status) {
      case 'PENDING':
      case 'DRAFT':
        return <span className="bg-yellow-100 text-yellow-800 px-3 py-1 rounded-full text-sm font-medium">قيد الانتظار</span>;
      case 'APPROVED':
        return <span className="bg-blue-100 text-blue-800 px-3 py-1 rounded-full text-sm font-medium">مُعتمد</span>;
      case 'COMPLETED':
      case 'RECEIVED':
        return <span className="bg-emerald-100 text-emerald-800 px-3 py-1 rounded-full text-sm font-medium">مكتمل / مُستلم</span>;
      default:
        return <span className="bg-gray-100 text-gray-800 px-3 py-1 rounded-full text-sm font-medium">{status}</span>;
    }
  };

  // --- PHASE 1: LIST VIEW ---
  const renderListView = () => (
    <div className="space-y-6">
      <div className="flex justify-between items-center">
        <div>
          <h2 className="text-2xl font-bold text-gray-800">أوامر الشراء</h2>
          <p className="text-gray-500 mt-1">إدارة ومتابعة طلبات الشراء للموردين</p>
        </div>
        <button
          onClick={() => setActiveView('CREATE')}
          className="bg-blue-600 hover:bg-blue-700 text-white px-4 py-2 rounded-lg flex items-center gap-2 transition-colors shadow-sm"
        >
          <Plus size={20} />
          <span>إنشاء أمر شراء جديد</span>
        </button>
      </div>

      <div className="bg-white rounded-xl shadow-sm border border-gray-100 overflow-hidden">
        <table className="w-full text-right">
          <thead className="bg-gray-50 border-b border-gray-100">
            <tr>
              <th className="px-6 py-4 text-sm font-semibold text-gray-600">رقم الأمر</th>
              <th className="px-6 py-4 text-sm font-semibold text-gray-600">المورد</th>
              <th className="px-6 py-4 text-sm font-semibold text-gray-600">التاريخ</th>
              <th className="px-6 py-4 text-sm font-semibold text-gray-600">الإجمالي (ج.م)</th>
              <th className="px-6 py-4 text-sm font-semibold text-gray-600">الحالة</th>
              <th className="px-6 py-4 text-sm font-semibold text-gray-600">الإجراءات</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-gray-100">
            {orders.map((po) => (
              <tr key={po.poId} className="hover:bg-gray-50 transition-colors">
                <td className="px-6 py-4 font-medium text-gray-900">{po.poNumber}</td>
                <td className="px-6 py-4 text-gray-700">{po.supplierName}</td>
                <td className="px-6 py-4 text-gray-600">{po.orderDate}</td>
                <td className="px-6 py-4 text-gray-900 font-semibold">{po.totalAmount}</td>
                <td className="px-6 py-4">{getStatusBadge(po.status)}</td>
                <td className="px-6 py-4">
                  {po.status === 'APPROVED' && (
                    <button
                      onClick={() => {
                        setSelectedPO(po);
                        setActiveView('RECEIVE');
                      }}
                      className="text-emerald-600 hover:text-emerald-800 bg-emerald-50 hover:bg-emerald-100 px-3 py-1.5 rounded-lg flex items-center gap-1 transition-colors text-sm font-medium"
                    >
                      <PackageCheck size={16} />
                      استلام
                    </button>
                  )}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );

  // --- PHASE 2: CREATE PO SCREEN ---
  const CreatePOForm = () => {
    const [supplierId, setSupplierId] = useState('');
    const [items, setItems] = useState([{ productId: '', quantity: 1, unitPrice: 0 }]);

    const handleProductChange = (index: number, productId: string) => {
      const product = MOCK_PRODUCTS.find(p => p.id.toString() === productId);
      const newItems = [...items];
      newItems[index] = { ...newItems[index], productId, unitPrice: product?.price || 0 };
      setItems(newItems);
    };

    const handleSaveDraft = async () => {
      // API call simulation
      const payload = {
        supplierId: parseInt(supplierId),
        items: items.map(item => ({
          productId: item.productId,
          quantity: item.quantity,
          unitPrice: item.unitPrice,
          discount: 0,
          odooTaxIds: []
        }))
      };
      console.log('POST /api/purchases/orders', payload);
      
      // Update local UI mock state
      const supplierName = MOCK_SUPPLIERS.find(s => s.id === parseInt(supplierId))?.name || 'غير معروف';
      const totalAmount = items.reduce((sum, item) => sum + (item.quantity * item.unitPrice), 0);
      const newOrder = { poId: Date.now(), poNumber: `PO-${Date.now().toString().slice(-4)}`, supplierName, orderDate: new Date().toISOString().split('T')[0], totalAmount, status: 'PENDING' };
      setOrders([newOrder, ...orders]);
      setActiveView('LIST');
    };

    return (
      <div className="bg-white rounded-xl shadow-sm border border-gray-100 p-6 max-w-4xl mx-auto">
        <div className="flex justify-between items-center mb-6 pb-4 border-b">
          <h2 className="text-xl font-bold flex items-center gap-2"><FileText className="text-blue-600"/> إنشاء أمر شراء كمسودة</h2>
          <button onClick={() => setActiveView('LIST')} className="text-gray-400 hover:text-gray-600"><X /></button>
        </div>

        <div className="space-y-6">
          <div>
            <label className="block text-sm font-semibold text-gray-700 mb-2">المورد</label>
            <select
              value={supplierId}
              onChange={(e) => setSupplierId(e.target.value)}
              className="w-full border border-gray-300 rounded-lg p-3 outline-none focus:border-blue-500 focus:ring-1 focus:ring-blue-500"
            >
              <option value="">-- اختر المورد --</option>
              {MOCK_SUPPLIERS.map(s => <option key={s.id} value={s.id}>{s.name}</option>)}
            </select>
          </div>

          <div>
            <h3 className="text-lg font-semibold text-gray-800 mb-3">الأصناف</h3>
            <div className="space-y-3">
              {items.map((item, index) => (
                <div key={index} className="flex gap-4 items-end bg-gray-50 p-4 rounded-lg border border-gray-100">
                  <div className="flex-1">
                    <label className="block text-sm text-gray-600 mb-1">المنتج</label>
                    <select
                      value={item.productId}
                      onChange={(e) => handleProductChange(index, e.target.value)}
                      className="w-full border border-gray-300 rounded-md p-2 outline-none focus:border-blue-500"
                    >
                      <option value="">اختر المنتج...</option>
                      {MOCK_PRODUCTS.map(p => <option key={p.id} value={p.id}>{p.name}</option>)}
                    </select>
                  </div>
                  <div className="w-24">
                    <label className="block text-sm text-gray-600 mb-1">الكمية</label>
                    <input
                      type="number"
                      min="1"
                      value={item.quantity}
                      onChange={(e) => {
                        const newItems = [...items];
                        newItems[index].quantity = parseInt(e.target.value) || 0;
                        setItems(newItems);
                      }}
                      className="w-full border border-gray-300 rounded-md p-2 text-center outline-none focus:border-blue-500"
                    />
                  </div>
                  <div className="w-28">
                    <label className="block text-sm text-gray-600 mb-1">سعر الوحدة</label>
                    <input type="number" disabled value={item.unitPrice} className="w-full border border-gray-200 bg-gray-100 rounded-md p-2 text-center text-gray-600" />
                  </div>
                  <div className="w-32">
                    <label className="block text-sm text-gray-600 mb-1">الإجمالي</label>
                    <div className="p-2 text-left font-bold text-gray-800 bg-white border border-transparent rounded-md">
                      {item.quantity * item.unitPrice} ج.م
                    </div>
                  </div>
                </div>
              ))}
            </div>
            <button
              onClick={() => setItems([...items, { productId: '', quantity: 1, unitPrice: 0 }])}
              className="mt-3 text-sm text-blue-600 hover:text-blue-800 font-medium flex items-center gap-1"
            >
              <Plus size={16} /> إضافة صنف آخر
            </button>
          </div>
        </div>

        <div className="mt-8 pt-4 border-t flex justify-end gap-3">
          <button onClick={() => setActiveView('LIST')} className="px-6 py-2 text-gray-600 hover:bg-gray-100 rounded-lg font-medium transition-colors">إلغاء</button>
          <button 
            disabled={!supplierId || !items[0].productId}
            onClick={handleSaveDraft} 
            className="px-6 py-2 bg-blue-600 hover:bg-blue-700 disabled:bg-blue-300 text-white rounded-lg font-medium transition-colors shadow-sm"
          >
            حفظ كمسودة
          </button>
        </div>
      </div>
    );
  };

  // --- PHASE 3: RECEIVE PO SCREEN (FEFO) ---
  const ReceivePOForm = () => {
    // Mocking expected items from the backend for the selected PO
    const [receiveItems, setReceiveItems] = useState([
      { lineId: 101, productName: 'أوجمنتين 1 جم', expectedQty: 50, receivedQuantity: 50, batchNumber: '', expiryDate: '' },
      { lineId: 102, productName: 'بنادول إكسترا 500 ملجم', expectedQty: 100, receivedQuantity: 100, batchNumber: '', expiryDate: '' }
    ]);

    const handleConfirmReceipt = async () => {
      const payload = {
        locationId: "11111111-1111-1111-1111-111111111111", // Main Warehouse
        items: receiveItems.map(item => ({
          lineId: item.lineId,
          receivedQuantity: item.receivedQuantity,
          batchNumber: item.batchNumber,
          expiryDate: item.expiryDate
        }))
      };
      console.log(`POST /api/purchases/orders/${selectedPO.poId}/receive`, payload);
      
      // Update local UI mock state
      const updatedOrders = orders.map(o => o.poId === selectedPO.poId ? { ...o, status: 'COMPLETED' } : o);
      setOrders(updatedOrders);
      setActiveView('LIST');
    };

    return (
      <div className="bg-white rounded-xl shadow-sm border border-gray-100 p-6 max-w-5xl mx-auto">
        <div className="flex justify-between items-center mb-6 pb-4 border-b">
          <div>
            <h2 className="text-xl font-bold flex items-center gap-2 text-emerald-800">
              <PackageCheck className="text-emerald-600"/> استلام أمر الشراء {selectedPO?.poNumber}
            </h2>
            <p className="text-gray-500 mt-1 text-sm">المورد: {selectedPO?.supplierName}</p>
          </div>
          <button onClick={() => setActiveView('LIST')} className="text-gray-400 hover:text-gray-600"><X /></button>
        </div>

        <div className="bg-blue-50 border border-blue-100 p-4 rounded-lg mb-6 text-sm text-blue-800">
          يرجى إدخال أرقام التشغيلة (Batch Number) وتواريخ الصلاحية الفعلية الموجودة على العبوات بدقة لضمان صحة نظام (FEFO).
        </div>

        <div className="space-y-4">
          {receiveItems.map((item, index) => (
            <div key={item.lineId} className="flex gap-4 items-end bg-gray-50 p-4 rounded-lg border border-gray-200">
              <div className="flex-1">
                <label className="block text-sm font-semibold text-gray-700 mb-1">الصنف</label>
                <div className="p-2 bg-white border border-gray-200 rounded-md text-gray-800 font-medium">
                  {item.productName}
                </div>
              </div>
              
              <div className="w-24">
                <label className="block text-sm text-gray-600 mb-1">المتوقع</label>
                <div className="p-2 text-center text-gray-500 bg-gray-100 rounded-md">
                  {item.expectedQty}
                </div>
              </div>

              <div className="w-32">
                <label className="block text-sm font-bold text-emerald-700 mb-1">الكمية المستلمة</label>
                <input
                  type="number"
                  min="0"
                  value={item.receivedQuantity}
                  onChange={(e) => {
                    const newItems = [...receiveItems];
                    newItems[index].receivedQuantity = parseInt(e.target.value) || 0;
                    setReceiveItems(newItems);
                  }}
                  className="w-full border-2 border-emerald-200 rounded-md p-2 text-center outline-none focus:border-emerald-500 focus:ring-1 focus:ring-emerald-500"
                />
              </div>

              <div className="w-40">
                <label className="block text-sm text-gray-700 font-medium mb-1">رقم التشغيلة (Batch)</label>
                <input
                  type="text"
                  placeholder="مثال: B-10992"
                  value={item.batchNumber}
                  onChange={(e) => {
                    const newItems = [...receiveItems];
                    newItems[index].batchNumber = e.target.value;
                    setReceiveItems(newItems);
                  }}
                  className="w-full border border-gray-300 rounded-md p-2 outline-none focus:border-blue-500"
                />
              </div>

              <div className="w-40">
                <label className="block text-sm text-gray-700 font-medium mb-1">تاريخ الصلاحية</label>
                <input
                  type="date"
                  value={item.expiryDate}
                  onChange={(e) => {
                    const newItems = [...receiveItems];
                    newItems[index].expiryDate = e.target.value;
                    setReceiveItems(newItems);
                  }}
                  className="w-full border border-gray-300 rounded-md p-2 outline-none focus:border-blue-500"
                />
              </div>
            </div>
          ))}
        </div>

        <div className="mt-8 pt-4 border-t flex justify-end gap-3">
          <button onClick={() => setActiveView('LIST')} className="px-6 py-2 text-gray-600 hover:bg-gray-100 rounded-lg font-medium transition-colors">إلغاء</button>
          <button 
            disabled={receiveItems.some(i => !i.batchNumber || !i.expiryDate)}
            onClick={handleConfirmReceipt} 
            className="px-6 py-2 bg-emerald-600 hover:bg-emerald-700 disabled:bg-emerald-300 text-white rounded-lg font-medium flex items-center gap-2 transition-colors shadow-sm"
          >
            <CheckCircle2 size={20} />
            تأكيد الاستلام وإضافته للمخزون
          </button>
        </div>
      </div>
    );
  };

  // --- RENDERER ---
  return (
    <div dir="rtl" className="p-6 min-h-screen bg-gray-50 font-sans">
      {activeView === 'LIST' && renderListView()}
      {activeView === 'CREATE' && <CreatePOForm />}
      {activeView === 'RECEIVE' && <ReceivePOForm />}
    </div>
  );
}
