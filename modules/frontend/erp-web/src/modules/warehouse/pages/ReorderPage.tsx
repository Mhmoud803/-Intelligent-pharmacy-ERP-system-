import { useState, useEffect, useMemo, useCallback } from 'react';
import {
  RefreshCw,
  Search,
  AlertTriangle,
  CheckCircle,
  Loader2,
  AlertCircle,
  Package,
} from 'lucide-react';
import {
  nodesApi,
  type NodeResponse,
  type NodeStockResponse,
} from '../api/warehouseApi';

interface ReorderRow extends NodeStockResponse {
  nodeId: number;
  nodeName: string;
  severity: 'critical' | 'below' | 'ok';
}

function getErrorMessage(err: any): string {
  if (typeof err === 'string') return err;
  return err?.message || err?.error || 'حدث خطأ غير متوقع';
}

function computeSeverity(stock: NodeStockResponse): 'critical' | 'below' | 'ok' {
  if (stock.stockStatus !== 'LOW') return 'ok';
  if (stock.reorderThreshold <= 0) return 'below';
  const ratio = stock.availableQuantity / stock.reorderThreshold;
  return ratio <= 0.25 ? 'critical' : 'below';
}

export default function ReorderPage() {
  const [rows, setRows] = useState<ReorderRow[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [search, setSearch] = useState('');
  const [selectedNode, setSelectedNode] = useState<'all' | string>('all');
  const [nodes, setNodes] = useState<NodeResponse[]>([]);

  const fetchData = useCallback(async () => {
    try {
      setLoading(true);
      setError(null);

      const nodeList = await nodesApi.getAll();
      setNodes(nodeList);

      const stockArrays = await Promise.all(
        nodeList.map((n) =>
          nodesApi
            .getStock(n.id)
            .then((stock) =>
              stock.map<ReorderRow>((s) => ({
                ...s,
                nodeId: n.id,
                nodeName: n.name,
                severity: computeSeverity(s),
              }))
            )
            .catch(() => [] as ReorderRow[])
        )
      );

      setRows(stockArrays.flat());
    } catch (err: any) {
      setError(getErrorMessage(err));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    fetchData();
  }, [fetchData]);

  const filteredRows = useMemo(() => {
    const term = search.trim().toLowerCase();
    return rows.filter((r) => {
      if (selectedNode !== 'all' && String(r.nodeId) !== selectedNode) return false;
      if (!term) return true;
      return (
        r.productName.toLowerCase().includes(term) ||
        r.nodeName.toLowerCase().includes(term)
      );
    });
  }, [rows, search, selectedNode]);

  const summary = useMemo(() => {
    const belowThreshold = filteredRows.filter((r) => r.severity !== 'ok').length;
    const safe = filteredRows.filter((r) => r.severity === 'ok').length;
    return { belowThreshold, safe, total: filteredRows.length };
  }, [filteredRows]);

  return (
    <div className="space-y-6">
      {/* Page Header */}
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-2xl font-bold text-gray-900">إعادة الطلب</h1>
          <p className="text-gray-500 mt-1">مراقبة مستويات المخزون وتنبيهات إعادة الطلب</p>
        </div>
        <button
          onClick={fetchData}
          disabled={loading}
          className="flex items-center gap-2 px-4 py-2.5 bg-amber-600 hover:bg-amber-700 text-white rounded-lg transition-colors font-medium disabled:opacity-50"
        >
          {loading ? (
            <Loader2 className="w-4 h-4 animate-spin" />
          ) : (
            <RefreshCw className="w-4 h-4" />
          )}
          تحديث
        </button>
      </div>

      {/* Summary */}
      <div className="grid grid-cols-1 sm:grid-cols-3 gap-6">
        <div className="bg-white rounded-xl shadow-sm border border-gray-200 p-6">
          <div className="flex items-center gap-3 mb-2">
            <div className="p-2 rounded-lg bg-red-100">
              <AlertTriangle className="w-5 h-5 text-red-600" />
            </div>
            <span className="text-sm text-gray-500">تحت الحد الأدنى</span>
          </div>
          <p className="text-3xl font-bold text-gray-900">{summary.belowThreshold}</p>
        </div>
        <div className="bg-white rounded-xl shadow-sm border border-gray-200 p-6">
          <div className="flex items-center gap-3 mb-2">
            <div className="p-2 rounded-lg bg-green-100">
              <CheckCircle className="w-5 h-5 text-green-600" />
            </div>
            <span className="text-sm text-gray-500">مستوى آمن</span>
          </div>
          <p className="text-3xl font-bold text-gray-900">{summary.safe}</p>
        </div>
        <div className="bg-white rounded-xl shadow-sm border border-gray-200 p-6">
          <div className="flex items-center gap-3 mb-2">
            <div className="p-2 rounded-lg bg-amber-100">
              <RefreshCw className="w-5 h-5 text-amber-600" />
            </div>
            <span className="text-sm text-gray-500">إجمالي المنتجات</span>
          </div>
          <p className="text-3xl font-bold text-gray-900">{summary.total}</p>
        </div>
      </div>

      {/* Filters */}
      <div className="bg-white rounded-xl shadow-sm border border-gray-200 p-4 flex flex-col sm:flex-row gap-3">
        <div className="relative flex-1 max-w-md">
          <Search className="absolute right-3 top-1/2 -translate-y-1/2 text-gray-400 w-5 h-5" />
          <input
            type="text"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            placeholder="بحث عن منتج أو فرع..."
            className="w-full pr-10 pl-4 py-2 border border-gray-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-amber-500"
          />
        </div>
        <select
          value={selectedNode}
          onChange={(e) =>
            setSelectedNode(e.target.value === 'all' ? 'all' : e.target.value)
          }
          className="px-4 py-2 border border-gray-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-amber-500 bg-white"
        >
          <option value="all">كل الفروع</option>
          {nodes.map((n) => (
            <option key={n.id} value={n.id}>
              {n.name}
            </option>
          ))}
        </select>
      </div>

      {/* Product Table */}
      <div className="bg-white rounded-xl shadow-sm border border-gray-200 overflow-hidden">
        {loading ? (
          <div className="flex flex-col items-center justify-center py-16 text-gray-400">
            <Loader2 className="w-10 h-10 animate-spin mb-3" />
            <p className="text-lg">جاري التحميل...</p>
          </div>
        ) : error ? (
          <div className="flex flex-col items-center justify-center py-16 text-red-500">
            <AlertCircle className="w-10 h-10 mb-3" />
            <p className="text-lg font-medium">حدث خطأ</p>
            <p className="text-sm mt-1">{error}</p>
            <button
              onClick={fetchData}
              className="mt-4 px-4 py-2 bg-amber-600 text-white rounded-lg hover:bg-amber-700"
            >
              إعادة المحاولة
            </button>
          </div>
        ) : filteredRows.length === 0 ? (
          <div className="flex flex-col items-center justify-center py-16 text-gray-400">
            <Package className="w-12 h-12 mb-3" />
            <p className="text-lg font-medium">لا توجد بيانات مخزون</p>
            <p className="text-sm mt-1">
              {rows.length === 0
                ? 'أضف فروعاً ومنتجات لرؤية حالة إعادة الطلب'
                : 'لا توجد نتائج مطابقة لمعايير البحث'}
            </p>
          </div>
        ) : (
          <table className="w-full">
            <thead className="bg-gray-50 border-b border-gray-200">
              <tr>
                <th className="text-right px-6 py-3 text-xs font-medium text-gray-500 uppercase tracking-wider">
                  المنتج
                </th>
                <th className="text-right px-6 py-3 text-xs font-medium text-gray-500 uppercase tracking-wider">
                  الفرع
                </th>
                <th className="text-right px-6 py-3 text-xs font-medium text-gray-500 uppercase tracking-wider">
                  المخزون الحالي
                </th>
                <th className="text-right px-6 py-3 text-xs font-medium text-gray-500 uppercase tracking-wider">
                  الحد الأدنى
                </th>
                <th className="text-right px-6 py-3 text-xs font-medium text-gray-500 uppercase tracking-wider">
                  الحالة
                </th>
              </tr>
            </thead>
            <tbody className="divide-y divide-gray-200">
              {filteredRows.map((row) => (
                <tr
                  key={`${row.nodeId}-${row.id}`}
                  className="hover:bg-gray-50 transition-colors"
                >
                  <td className="px-6 py-4 text-sm font-medium text-gray-900">
                    {row.productName}
                  </td>
                  <td className="px-6 py-4 text-sm text-gray-600">{row.nodeName}</td>
                  <td className="px-6 py-4 text-sm text-gray-900 font-semibold">
                    {row.availableQuantity}
                  </td>
                  <td className="px-6 py-4 text-sm text-gray-500">{row.reorderThreshold}</td>
                  <td className="px-6 py-4">
                    {row.severity === 'ok' ? (
                      <span className="inline-flex items-center gap-1 px-2.5 py-0.5 rounded-full text-xs font-medium bg-green-100 text-green-800">
                        <CheckCircle className="w-3 h-3" /> آمن
                      </span>
                    ) : row.severity === 'critical' ? (
                      <span className="inline-flex items-center gap-1 px-2.5 py-0.5 rounded-full text-xs font-medium bg-red-100 text-red-800">
                        <AlertTriangle className="w-3 h-3" /> حرج
                      </span>
                    ) : (
                      <span className="inline-flex items-center gap-1 px-2.5 py-0.5 rounded-full text-xs font-medium bg-yellow-100 text-yellow-800">
                        <AlertTriangle className="w-3 h-3" /> منخفض
                      </span>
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
