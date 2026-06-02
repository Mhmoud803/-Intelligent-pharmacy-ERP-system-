import { useCallback, useEffect, useState } from 'react';
import {
  Package,
  Layers,
  Loader2,
  AlertCircle,
  Calendar,
  Clock,
  RefreshCw,
  ShoppingCart,
} from 'lucide-react';
import { format, differenceInDays } from 'date-fns';
import { ar } from 'date-fns/locale';
import { toast } from 'sonner';
import { useAuth } from '../../auth/AuthContext';
import { extractLocationIdFromToken } from '../../auth/authUtils';
import {
  warehouseStockApi,
  nodesApi,
  type WarehouseResponse,
  type WarehouseBatchDto,
  type WarehouseProductSumDto,
} from '../api/warehouseApi';

const MAIN_WAREHOUSE_LOCATION_ID = '11111111-1111-1111-1111-111111111111';

type TabId = 'batches' | 'products';

function getErrorMessage(err: unknown): string {
  if (typeof err === 'string') return err;
  const e = err as { message?: string; error?: string };
  return e?.message || e?.error || 'حدث خطأ غير متوقع';
}

function getExpiryStatus(expiryDateStr: string | null) {
  if (!expiryDateStr) return { text: 'غير محدد', color: 'bg-gray-100 text-gray-800 border-gray-200' };

  const daysUntilExpiry = differenceInDays(new Date(expiryDateStr), new Date());

  if (daysUntilExpiry < 0) {
    return { text: 'منتهية', color: 'bg-red-100 text-red-800 border-red-200' };
  }
  if (daysUntilExpiry <= 90) {
    return { text: 'قريبة الانتهاء', color: 'bg-orange-100 text-orange-800 border-orange-200' };
  }
  return { text: 'صالح / نشط', color: 'bg-emerald-100 text-emerald-800 border-emerald-200' };
}

export default function WarehouseStockPage() {
  const { locationId: authLocationId, token } = useAuth();
  const [activeTab, setActiveTab] = useState<TabId>('batches');
  const [assignedWarehouse, setAssignedWarehouse] = useState<WarehouseResponse | null>(null);
  const [batches, setBatches] = useState<WarehouseBatchDto[]>([]);
  const [productSums, setProductSums] = useState<WarehouseProductSumDto[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [replenishingProductId, setReplenishingProductId] = useState<string | null>(null);

  const resolvedLocationId =
    authLocationId ??
    (token ? extractLocationIdFromToken(token) : null) ??
    assignedWarehouse?.locationId ??
    null;

  const activeLocationId = resolvedLocationId;
  const isMainWarehouse =
    assignedWarehouse?.isMainWarehouse === true ||
    activeLocationId === MAIN_WAREHOUSE_LOCATION_ID;

  const loadStock = useCallback(async (locationId: string) => {
    try {
      setLoading(true);
      setError(null);
      const [batchData, sumData] = await Promise.all([
        warehouseStockApi.getBatches(locationId),
        warehouseStockApi.getProductSums(locationId),
      ]);
      setBatches(batchData);
      setProductSums(sumData);
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    if (!resolvedLocationId) {
      setLoading(false);
      setError('حسابك غير مرتبط بموقع مستودع. سجّل الخروج ثم الدخول مرة أخرى بعد تعيين موقعك، أو تواصل مع المسؤول.');
      return;
    }

    (async () => {
      try {
        setLoading(true);
        setError(null);
        try {
          const warehouse = await warehouseStockApi.getCurrentWarehouse();
          setAssignedWarehouse(warehouse);
        } catch {
          // Name may be unavailable; stock still loads for JWT locationId
        }
        await loadStock(resolvedLocationId);
      } catch (err) {
        setError(getErrorMessage(err));
        setLoading(false);
      }
    })();
  }, [resolvedLocationId, loadStock]);

  const handleReplenishment = async (product: WarehouseProductSumDto) => {
    const defaultQty = Math.max(1, Math.ceil(product.totalValidQuantity * 0.25));
    const input = window.prompt('أدخل الكمية المطلوبة للاستعاضة:', String(defaultQty));
    if (!input) return;

    const requestedQty = parseInt(input, 10);
    if (Number.isNaN(requestedQty) || requestedQty <= 0) {
      toast.error('الكمية يجب أن تكون رقماً موجباً');
      return;
    }

    if (!activeLocationId) {
      toast.error('لا يوجد موقع مرتبط بحسابك');
      return;
    }

    try {
      setReplenishingProductId(product.productId);
      // All locations (including Main Warehouse) use the same flow.
      // The backend enforces: WAREHOUSE → target = Main Warehouse (self-request for purchasing).
      // BRANCH/PHARMACY → target = parent warehouse.
      await warehouseStockApi.createReplenishmentRequest({
        productId: product.productId,
        requestedQty,
        locationId: activeLocationId,
        targetLocationId: MAIN_WAREHOUSE_LOCATION_ID,
        notes: `طلب استعاضة — يُعالَج في المستودع الرئيسي (${assignedWarehouse?.name ?? ''})`,
      });
      toast.success('تم إرسال طلب الاستعاضة بنجاح');
    } catch (err) {
      toast.error(getErrorMessage(err));
    } finally {
      setReplenishingProductId(null);
    }
  };

  const tabs: { id: TabId; label: string; icon: typeof Package }[] = [
    { id: 'batches', label: 'التشغيلات (Batches)', icon: Layers },
    { id: 'products', label: 'إجمالي الأصناف (Products Sum)', icon: Package },
  ];

  return (
    <div className="space-y-6" dir="rtl">
      <div className="flex flex-col md:flex-row md:items-center md:justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-gray-900">مخزون المستودع</h1>
          <p className="text-gray-500 mt-1">عرض التشغيلات والأصناف المجمّعة لمستودعك المعيّن فقط</p>
        </div>
        <div className="flex items-center gap-3">
          <p className="text-sm text-gray-700 bg-amber-50 border border-amber-200 rounded-lg px-4 py-2">
            <span className="text-gray-500">المستودع النشط: </span>
            <span className="font-semibold text-gray-900">
              {assignedWarehouse?.name ??
                (loading ? 'جاري التحميل...' : activeLocationId ? 'مستودعك المعيّن' : '—')}
            </span>
          </p>
          <button
            type="button"
            onClick={() => activeLocationId && loadStock(activeLocationId)}
            disabled={loading || !activeLocationId}
            className="flex items-center gap-2 px-3 py-2 border border-gray-300 rounded-lg text-sm hover:bg-gray-50 disabled:opacity-50"
          >
            <RefreshCw className={`w-4 h-4 ${loading ? 'animate-spin' : ''}`} />
            تحديث
          </button>
        </div>
      </div>

      {!activeLocationId && !loading && (
        <div className="p-4 bg-yellow-50 text-yellow-800 rounded-lg flex items-center gap-2">
          <AlertCircle className="w-5 h-5 shrink-0" />
          حسابك غير مرتبط بموقع مستودع. تواصل مع المسؤول لتعيين موقع عملك.
        </div>
      )}

      <div className="flex gap-2 border-b border-gray-200">
        {tabs.map((tab) => {
          const Icon = tab.icon;
          const active = activeTab === tab.id;
          return (
            <button
              key={tab.id}
              type="button"
              onClick={() => setActiveTab(tab.id)}
              className={`flex items-center gap-2 px-4 py-3 text-sm font-medium border-b-2 transition-colors ${
                active
                  ? 'border-amber-600 text-amber-700'
                  : 'border-transparent text-gray-500 hover:text-gray-700'
              }`}
            >
              <Icon className="w-4 h-4" />
              {tab.label}
            </button>
          );
        })}
      </div>

      {error && (
        <div className="p-4 bg-red-50 text-red-600 rounded-lg flex items-center gap-2">
          <AlertCircle className="w-5 h-5" />
          {error}
        </div>
      )}

      {loading ? (
        <div className="flex items-center justify-center py-24 text-gray-400">
          <Loader2 className="w-10 h-10 animate-spin" />
        </div>
      ) : activeTab === 'batches' ? (
        <BatchesGrid batches={batches} />
      ) : (
        <ProductsSumGrid
          products={productSums}
          isMainWarehouse={isMainWarehouse}
          replenishingProductId={replenishingProductId}
          onReplenish={handleReplenishment}
        />
      )}
    </div>
  );
}

function BatchesGrid({ batches }: { batches: WarehouseBatchDto[] }) {
  return (
    <div className="bg-white rounded-xl shadow-sm border border-gray-200 overflow-hidden">
      <div className="overflow-x-auto">
        <table className="w-full text-right">
          <thead className="bg-gray-50 border-b border-gray-200">
            <tr>
              <th className="px-6 py-4 text-sm font-semibold text-gray-900">رقم التشغيلة</th>
              <th className="px-6 py-4 text-sm font-semibold text-gray-900">اسم المنتج</th>
              <th className="px-6 py-4 text-sm font-semibold text-gray-900">الكمية</th>
              <th className="px-6 py-4 text-sm font-semibold text-gray-900">تاريخ الصلاحية</th>
              <th className="px-6 py-4 text-sm font-semibold text-gray-900">حالة الصلاحية</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-gray-100">
            {batches.length === 0 ? (
              <tr>
                <td colSpan={5} className="px-6 py-8 text-center text-gray-500">
                  <Package className="w-8 h-8 mx-auto mb-2 text-gray-400" />
                  لا توجد تشغيلات فعالة في هذا المستودع
                </td>
              </tr>
            ) : (
              batches.map((batch) => {
                const status = getExpiryStatus(batch.expiryDate);
                return (
                  <tr key={batch.id} className="hover:bg-gray-50 transition-colors">
                    <td className="px-6 py-4 text-sm font-medium text-gray-900">
                      {batch.batchNumber || '—'}
                    </td>
                    <td className="px-6 py-4 text-sm text-gray-600">{batch.productName}</td>
                    <td className="px-6 py-4 text-sm font-semibold text-gray-900">{batch.quantity}</td>
                    <td className="px-6 py-4 text-sm text-gray-600">
                      <span className="inline-flex items-center gap-2">
                        <Calendar className="w-4 h-4 text-gray-400" />
                        {batch.expiryDate
                          ? format(new Date(batch.expiryDate), 'PPP', { locale: ar })
                          : '—'}
                      </span>
                    </td>
                    <td className="px-6 py-4">
                      <span
                        className={`inline-flex items-center gap-1.5 px-2.5 py-1 rounded-full text-xs font-medium border ${status.color}`}
                      >
                        <Clock className="w-3.5 h-3.5" />
                        {status.text}
                      </span>
                    </td>
                  </tr>
                );
              })
            )}
          </tbody>
        </table>
      </div>
    </div>
  );
}

function ProductsSumGrid({
  products,
  isMainWarehouse,
  replenishingProductId,
  onReplenish,
}: {
  products: WarehouseProductSumDto[];
  isMainWarehouse: boolean;
  replenishingProductId: string | null;
  onReplenish: (product: WarehouseProductSumDto) => void;
}) {
  return (
    <div className="bg-white rounded-xl shadow-sm border border-gray-200 overflow-hidden">
      <div className="overflow-x-auto">
        <table className="w-full text-right">
          <thead className="bg-gray-50 border-b border-gray-200">
            <tr>
              <th className="px-6 py-4 text-sm font-semibold text-gray-900">المنتج</th>
              <th className="px-6 py-4 text-sm font-semibold text-gray-900">SKU</th>
              <th className="px-6 py-4 text-sm font-semibold text-gray-900">إجمالي الكمية الصالحة</th>
              <th className="px-6 py-4 text-sm font-semibold text-gray-900">الإجراءات</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-gray-100">
            {products.length === 0 ? (
              <tr>
                <td colSpan={4} className="px-6 py-8 text-center text-gray-500">
                  لا توجد أصناف في هذا المستودع
                </td>
              </tr>
            ) : (
              products.map((product) => (
                <tr key={product.productId} className="hover:bg-gray-50 transition-colors">
                  <td className="px-6 py-4 text-sm font-medium text-gray-900">{product.productName}</td>
                  <td className="px-6 py-4 text-sm font-mono text-gray-600">{product.sku || '—'}</td>
                  <td className="px-6 py-4 text-sm font-semibold text-gray-900">
                    {(product.totalValidQuantity || 0).toLocaleString('ar-EG')}
                  </td>
                  <td className="px-6 py-4">
                    <button
                      type="button"
                      onClick={() => onReplenish(product)}
                      disabled={replenishingProductId === product.productId}
                      className="inline-flex items-center gap-1.5 px-3 py-1.5 text-xs font-medium bg-amber-50 text-amber-700 hover:bg-amber-100 rounded-lg transition-colors disabled:opacity-50"
                    >
                      {replenishingProductId === product.productId ? (
                        <Loader2 className="w-3.5 h-3.5 animate-spin" />
                      ) : (
                        <ShoppingCart className="w-3.5 h-3.5" />
                      )}
                      طلب استعاضة
                      {isMainWarehouse && (
                        <span className="text-[10px] text-amber-500">(مشتريات)</span>
                      )}
                    </button>
                  </td>
                </tr>
              ))
            )}
          </tbody>
        </table>
      </div>
    </div>
  );
}
