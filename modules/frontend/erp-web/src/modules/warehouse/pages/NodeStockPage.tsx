import { useState, useEffect, useCallback } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import {
  Package,
  ArrowRight,
  Loader2,
  AlertCircle,
  AlertTriangle,
  CheckCircle,
  Zap,
} from 'lucide-react';
import { toast } from 'sonner';
import {
  nodesApi,
  type NodeResponse,
  type NodeStockResponse,
  type StockRequestResponse,
} from '../api/warehouseApi';

function getErrorMessage(err: any): string {
  if (typeof err === 'string') return err;
  return err?.message || err?.error || 'حدث خطأ غير متوقع';
}

const REQUEST_STATUS_CONFIG: Record<string, { label: string; style: string }> = {
  PENDING:    { label: 'قيد المعالجة',             style: 'bg-yellow-100 text-yellow-800' },
  FULFILLED:  { label: 'تم التوريد من المستودع',   style: 'bg-green-100 text-green-800' },
  REDIRECTED: { label: 'تم التحويل من فرع آخر',   style: 'bg-blue-100 text-blue-800' },
  ESCALATED:  { label: 'تم رفع طلب شراء',         style: 'bg-red-100 text-red-800' },
};

export default function NodeStockPage() {
  const { nodeId } = useParams<{ nodeId: string }>();
  const navigate = useNavigate();

  const [node, setNode] = useState<NodeResponse | null>(null);
  const [stocks, setStocks] = useState<NodeStockResponse[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [checkingProduct, setCheckingProduct] = useState<number | null>(null);
  const [lastResult, setLastResult] = useState<StockRequestResponse | null>(null);

  const id = Number(nodeId);

  const fetchData = useCallback(async () => {
    try {
      setLoading(true);
      setError(null);
      const [nodeData, stockData] = await Promise.all([
        nodesApi.getById(id),
        nodesApi.getStock(id),
      ]);
      setNode(nodeData);
      setStocks(Array.isArray(stockData) ? stockData : []);
    } catch (err: any) {
      setError(getErrorMessage(err));
    } finally {
      setLoading(false);
    }
  }, [id]);

  useEffect(() => { fetchData(); }, [fetchData]);

  const handleCheckLowStock = async (productId: number) => {
    try {
      setCheckingProduct(productId);
      setLastResult(null);
      const result = await nodesApi.checkLowStock(id, productId);
      if (result && result.id) {
        setLastResult(result);
        const cfg = REQUEST_STATUS_CONFIG[result.status];
        toast.success(`تم معالجة الطلب: ${cfg?.label || result.status}`);
      } else {
        toast.info('المخزون كافٍ — لا حاجة لطلب تعبئة');
      }
      fetchData();
    } catch (err: any) {
      toast.error(getErrorMessage(err));
    } finally {
      setCheckingProduct(null);
    }
  };

  if (loading) {
    return (
      <div className="flex flex-col items-center justify-center py-24 text-gray-400">
        <Loader2 className="w-10 h-10 animate-spin mb-3" />
        <p className="text-lg">جاري التحميل...</p>
      </div>
    );
  }

  if (error) {
    return (
      <div className="flex flex-col items-center justify-center py-24 text-red-500">
        <AlertCircle className="w-10 h-10 mb-3" />
        <p className="text-lg font-medium">حدث خطأ</p>
        <p className="text-sm mt-1">{error}</p>
        <button onClick={fetchData} className="mt-4 px-4 py-2 bg-amber-600 text-white rounded-lg hover:bg-amber-700">
          إعادة المحاولة
        </button>
      </div>
    );
  }

  const lowCount = stocks.filter(s => s.stockStatus === 'LOW').length;

  return (
    <div className="space-y-6">
      {/* Header */}
      <div className="flex items-center justify-between">
        <div>
          <button
            onClick={() => navigate('/warehouse/nodes')}
            className="flex items-center gap-1 text-sm text-amber-600 hover:text-amber-700 mb-2"
          >
            <ArrowRight className="w-4 h-4" />
            العودة إلى الفروع
          </button>
          <h1 className="text-2xl font-bold text-gray-900">مخزون: {node?.name}</h1>
          <p className="text-gray-500 mt-1">المستودع: {node?.warehouseName} — {node?.location || '—'}</p>
        </div>
      </div>

      {/* Summary */}
      <div className="grid grid-cols-2 md:grid-cols-3 gap-4">
        <div className="bg-amber-50 border border-amber-200 rounded-xl p-4">
          <p className="text-sm font-medium text-amber-700">عدد المنتجات</p>
          <p className="text-2xl font-bold text-amber-900 mt-1">{stocks.length}</p>
        </div>
        <div className="bg-green-50 border border-green-200 rounded-xl p-4">
          <p className="text-sm font-medium text-green-700">مخزون طبيعي</p>
          <p className="text-2xl font-bold text-green-900 mt-1">{stocks.length - lowCount}</p>
        </div>
        <div className={`rounded-xl p-4 border ${lowCount > 0 ? 'bg-red-50 border-red-200' : 'bg-gray-50 border-gray-200'}`}>
          <p className={`text-sm font-medium ${lowCount > 0 ? 'text-red-700' : 'text-gray-700'}`}>مخزون منخفض</p>
          <p className={`text-2xl font-bold mt-1 ${lowCount > 0 ? 'text-red-900' : 'text-gray-900'}`}>{lowCount}</p>
        </div>
      </div>

      {/* Last orchestration result */}
      {lastResult && (
        <div className={`rounded-xl p-4 border ${
          lastResult.status === 'FULFILLED' ? 'bg-green-50 border-green-200' :
          lastResult.status === 'REDIRECTED' ? 'bg-blue-50 border-blue-200' :
          lastResult.status === 'ESCALATED' ? 'bg-red-50 border-red-200' :
          'bg-yellow-50 border-yellow-200'
        }`}>
          <div className="flex items-center gap-2 mb-1">
            <Zap className="w-5 h-5" />
            <span className="font-semibold">نتيجة آخر طلب تعبئة</span>
          </div>
          <p className="text-sm">
            المنتج: <strong>{lastResult.productName}</strong> — الكمية: <strong>{lastResult.requestedQuantity}</strong>
          </p>
          <p className="text-sm mt-1">
            النتيجة: <span className={`inline-flex items-center px-2 py-0.5 rounded-full text-xs font-medium ${REQUEST_STATUS_CONFIG[lastResult.status]?.style}`}>
              {REQUEST_STATUS_CONFIG[lastResult.status]?.label}
            </span>
          </p>
          {lastResult.sourceDescription && (
            <p className="text-sm text-gray-600 mt-1">{lastResult.sourceDescription}</p>
          )}
        </div>
      )}

      {/* Stock table */}
      <div className="bg-white rounded-xl shadow-sm border border-gray-200 overflow-hidden">
        {stocks.length === 0 ? (
          <div className="flex flex-col items-center justify-center py-16 text-gray-400">
            <Package className="w-12 h-12 mb-3" />
            <p className="text-lg font-medium">لا يوجد مخزون مسجل لهذا الفرع</p>
          </div>
        ) : (
          <table className="w-full">
            <thead className="bg-gray-50 border-b border-gray-200">
              <tr>
                <th className="text-right px-6 py-3 text-xs font-medium text-gray-500">المنتج</th>
                <th className="text-right px-6 py-3 text-xs font-medium text-gray-500">الكمية المتاحة</th>
                <th className="text-right px-6 py-3 text-xs font-medium text-gray-500">حد إعادة الطلب</th>
                <th className="text-right px-6 py-3 text-xs font-medium text-gray-500">الحالة</th>
                <th className="text-right px-6 py-3 text-xs font-medium text-gray-500">الإجراءات</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-gray-200">
              {stocks.map((s) => (
                <tr key={s.id} className="hover:bg-gray-50 transition-colors">
                  <td className="px-6 py-4 text-sm font-medium text-gray-900">{s.productName}</td>
                  <td className="px-6 py-4 text-sm font-semibold text-gray-900">{s.availableQuantity}</td>
                  <td className="px-6 py-4 text-sm text-gray-600">{s.reorderThreshold}</td>
                  <td className="px-6 py-4">
                    {s.stockStatus === 'LOW' ? (
                      <span className="inline-flex items-center gap-1 px-2.5 py-1 rounded-full text-xs font-medium bg-red-100 text-red-700">
                        <AlertTriangle className="w-3 h-3" />
                        منخفض
                      </span>
                    ) : (
                      <span className="inline-flex items-center gap-1 px-2.5 py-1 rounded-full text-xs font-medium bg-green-100 text-green-700">
                        <CheckCircle className="w-3 h-3" />
                        طبيعي
                      </span>
                    )}
                  </td>
                  <td className="px-6 py-4">
                    {s.stockStatus === 'LOW' && (
                      <button
                        onClick={() => handleCheckLowStock(s.productId)}
                        disabled={checkingProduct === s.productId}
                        className="flex items-center gap-1 px-3 py-1.5 text-xs font-medium bg-amber-50 text-amber-700 hover:bg-amber-100 rounded-lg transition-colors disabled:opacity-50"
                      >
                        {checkingProduct === s.productId ? (
                          <Loader2 className="w-3.5 h-3.5 animate-spin" />
                        ) : (
                          <Zap className="w-3.5 h-3.5" />
                        )}
                        فحص نقص المخزون
                      </button>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </div>
    </div>
  );
}
