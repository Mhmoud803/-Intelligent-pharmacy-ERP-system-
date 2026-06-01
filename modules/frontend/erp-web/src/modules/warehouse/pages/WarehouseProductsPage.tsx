import React, { useState, useEffect, useCallback } from 'react';
import { Card, CardContent } from '../../inventory/components/ui/card';
import { Button } from '../../inventory/components/ui/button';
import {
  PackageOpen,
  ArrowRightCircle,
  Loader2,
  Inbox,
  Layers,
  ClipboardList,
  Plus,
  Search,
} from 'lucide-react';
import { toast } from 'sonner';
import { useAuth } from '../../auth/AuthContext';
import { extractLocationIdFromToken } from '../../auth/authUtils';
import {
  productRequestsApi,
  warehouseProductsApi,
  warehouseStockApi,
  type ProductAdditionRequestDTO,
  type WarehouseProductMasterDTO,
} from '../api/warehouseApi';
import { CreateProductDialog, type ProductFormData } from '../components/CreateProductDialog';

type TabId = 'master' | 'requests';

const MAIN_WAREHOUSE_LOCATION_ID = '11111111-1111-1111-1111-111111111111';

export default function WarehouseProductsPage() {
  const { locationId: authLocationId, token } = useAuth();
  const [activeTab, setActiveTab] = useState<TabId>('master');
  const [activeLocationId, setActiveLocationId] = useState('');
  const [isMainWarehouse, setIsMainWarehouse] = useState(false);
  const [warehouseName, setWarehouseName] = useState('');

  const [products, setProducts] = useState<WarehouseProductMasterDTO[]>([]);
  const [productSearch, setProductSearch] = useState('');
  const [productsLoading, setProductsLoading] = useState(false);

  const [requests, setRequests] = useState<ProductAdditionRequestDTO[]>([]);
  const [requestsLoading, setRequestsLoading] = useState(false);

  const [showCreateDialog, setShowCreateDialog] = useState(false);
  const [selectedRequest, setSelectedRequest] = useState<ProductAdditionRequestDTO | null>(null);
  const [evaluateMode, setEvaluateMode] = useState(false);

  const resolvedLocationId =
    authLocationId ?? (token ? extractLocationIdFromToken(token) : null) ?? activeLocationId;

  const initLocation = useCallback(async () => {
    const loc =
      authLocationId ?? (token ? extractLocationIdFromToken(token) : null) ?? '';
    if (loc) {
      setActiveLocationId(loc);
      setIsMainWarehouse(loc === MAIN_WAREHOUSE_LOCATION_ID);
    }
    try {
      const wh = await warehouseStockApi.getCurrentWarehouse();
      setWarehouseName(wh.name);
      setIsMainWarehouse(wh.isMainWarehouse === true || wh.locationId === MAIN_WAREHOUSE_LOCATION_ID);
      if (wh.locationId) setActiveLocationId(wh.locationId);
    } catch {
      if (loc) setActiveLocationId(loc);
    }
  }, [authLocationId, token]);

  const fetchProducts = useCallback(async (locId: string) => {
    setProductsLoading(true);
    try {
      const data = await warehouseProductsApi.getMasterProducts(locId);
      setProducts(data);
    } catch {
      toast.error('تعذر تحميل قائمة المنتجات');
    } finally {
      setProductsLoading(false);
    }
  }, []);

  const fetchRequests = useCallback(async (locId: string) => {
    setRequestsLoading(true);
    try {
      const data = await productRequestsApi.getAssignedRequests(locId);
      setRequests(data);
    } catch {
      toast.error('تعذر تحميل طلبات إضافة الأصناف');
    } finally {
      setRequestsLoading(false);
    }
  }, []);

  useEffect(() => {
    initLocation();
  }, [initLocation]);

  useEffect(() => {
    if (!resolvedLocationId) return;
    if (activeTab === 'master') fetchProducts(resolvedLocationId);
    else fetchRequests(resolvedLocationId);
  }, [activeTab, resolvedLocationId, fetchProducts, fetchRequests]);

  const filteredProducts = products.filter((p) => {
    const term = productSearch.trim().toLowerCase();
    if (!term) return true;
    return (
      p.name.toLowerCase().includes(term) ||
      (p.sku?.toLowerCase().includes(term) ?? false) ||
      (p.barcode?.toLowerCase().includes(term) ?? false)
    );
  });

  const handleForward = async (id: number) => {
    if (!resolvedLocationId) return;
    try {
      await productRequestsApi.forwardRequest(id, resolvedLocationId);
      toast.success('تم تحويل الطلب إلى المستودع الرئيسي');
      fetchRequests(resolvedLocationId);
    } catch (err: unknown) {
      const e = err as { message?: string };
      toast.error(e?.message || 'فشل في تحويل الطلب');
    }
  };

  const openStandaloneCreate = () => {
    setSelectedRequest(null);
    setEvaluateMode(false);
    setShowCreateDialog(true);
  };

  const openEvaluate = (request: ProductAdditionRequestDTO) => {
    setSelectedRequest(request);
    setEvaluateMode(true);
    setShowCreateDialog(true);
  };

  const handleStandaloneCreateSuccess = () => {
    setShowCreateDialog(false);
    toast.success('تم إضافة المنتج الجديد بنجاح إلى النظام');
    if (resolvedLocationId) fetchProducts(resolvedLocationId);
  };

  const handleDialogSuccess = async () => {
    setShowCreateDialog(false);
    setSelectedRequest(null);
    setEvaluateMode(false);
    if (resolvedLocationId) {
      fetchRequests(resolvedLocationId);
      fetchProducts(resolvedLocationId);
    }
  };

  const buildEvaluatePayload = (data: ProductFormData) => ({
    name: data.name,
    barcode: data.barcode || undefined,
    sku: data.sku || undefined,
    scientificName: data.scientificName || undefined,
    description: data.description || undefined,
    cost: data.cost,
    sellingPrice: data.sellingPrice,
    isDrug: data.isDrug,
    controlledSubstance: data.controlledSubstance,
    primaryCategoryId: data.primaryCategoryId,
  });

  const tabs: { id: TabId; label: string; icon: typeof Layers }[] = [
    { id: 'master', label: 'المنتجات', icon: Layers },
    { id: 'requests', label: 'طلبات إضافة الأصناف', icon: ClipboardList },
  ];

  return (
    <div className="p-6 space-y-6 animate-in fade-in duration-500" dir="rtl">
      <div className="flex flex-col md:flex-row md:justify-between md:items-center gap-4 bg-white p-6 rounded-2xl shadow-sm border border-gray-100">
        <div className="flex items-center gap-3">
          <div className="p-3 bg-indigo-50 text-indigo-600 rounded-xl">
            <PackageOpen className="w-6 h-6" />
          </div>
          <div>
            <h1 className="text-2xl font-bold text-gray-900">إدارة المنتجات</h1>
            <p className="text-sm text-gray-500 mt-1">
              مركز البيانات الرئيسية للأصناف
              {warehouseName ? ` — ${warehouseName}` : ''}
              {isMainWarehouse ? ' (مستودع رئيسي)' : ''}
            </p>
          </div>
        </div>
        {isMainWarehouse && activeTab === 'master' && (
          <Button
            onClick={openStandaloneCreate}
            className="bg-indigo-600 hover:bg-indigo-700 text-white font-semibold flex items-center gap-2"
          >
            <Plus className="w-5 h-5" />
            إضافة صنف جديد
          </Button>
        )}
      </div>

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
                  ? 'border-indigo-600 text-indigo-700'
                  : 'border-transparent text-gray-500 hover:text-gray-700'
              }`}
            >
              <Icon className="w-4 h-4" />
              {tab.label}
            </button>
          );
        })}
      </div>

      {activeTab === 'master' ? (
        <Card className="border-0 shadow-lg rounded-2xl overflow-hidden">
          <div className="p-4 border-b border-gray-100 flex items-center gap-3 bg-gray-50">
            <Search className="w-5 h-5 text-gray-400" />
            <input
              type="text"
              value={productSearch}
              onChange={(e) => setProductSearch(e.target.value)}
              placeholder="بحث بالاسم أو SKU أو الباركود..."
              className="flex-1 bg-transparent border-0 focus:outline-none text-sm"
            />
          </div>
          <CardContent className="p-0">
            <table className="w-full text-sm text-right">
              <thead className="bg-gray-50 border-b border-gray-100 text-gray-600 font-medium">
                <tr>
                  <th className="px-6 py-4">اسم المنتج</th>
                  <th className="px-6 py-4">SKU</th>
                  <th className="px-6 py-4">الباركود</th>
                  <th className="px-6 py-4">التصنيف</th>
                  <th className="px-6 py-4">سعر البيع</th>
                  <th className="px-6 py-4 text-center">عدد التشغيلات</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-gray-50 bg-white">
                {productsLoading ? (
                  <tr>
                    <td colSpan={6} className="text-center py-12">
                      <Loader2 className="w-8 h-8 animate-spin mx-auto text-indigo-600" />
                    </td>
                  </tr>
                ) : filteredProducts.length === 0 ? (
                  <tr>
                    <td colSpan={6} className="text-center py-12 text-gray-500">
                      لا توجد منتجات
                    </td>
                  </tr>
                ) : (
                  filteredProducts.map((p) => (
                    <tr key={p.id} className="hover:bg-indigo-50/30 transition-colors">
                      <td className="px-6 py-4 font-semibold text-gray-900">{p.name}</td>
                      <td className="px-6 py-4 font-mono text-gray-600">{p.sku || '—'}</td>
                      <td className="px-6 py-4 font-mono text-gray-600">{p.barcode || '—'}</td>
                      <td className="px-6 py-4 text-gray-600">{p.primaryCategory || '—'}</td>
                      <td className="px-6 py-4 text-gray-900">
                        {p.sellingPrice != null ? p.sellingPrice.toLocaleString('ar-EG') : '—'}
                      </td>
                      <td className="px-6 py-4 text-center">
                        <span className="inline-flex min-w-[2rem] justify-center px-2.5 py-1 rounded-full bg-indigo-100 text-indigo-800 text-xs font-bold">
                          {p.activeBatchesCount}
                        </span>
                      </td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </CardContent>
        </Card>
      ) : (
        <Card className="border-0 shadow-lg rounded-2xl overflow-hidden">
          <CardContent className="p-0">
            <table className="w-full text-sm text-right">
              <thead className="bg-gray-50 border-b border-gray-100 text-gray-600 font-medium">
                <tr>
                  <th className="px-6 py-4">رقم الطلب</th>
                  <th className="px-6 py-4">اسم الصنف المقترح</th>
                  <th className="px-6 py-4">الفرع الطالب</th>
                  <th className="px-6 py-4">تاريخ الطلب</th>
                  <th className="px-6 py-4">الحالة</th>
                  <th className="px-6 py-4 text-center">الإجراءات</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-gray-50 bg-white">
                {requestsLoading ? (
                  <tr>
                    <td colSpan={6} className="text-center py-12">
                      <Loader2 className="w-8 h-8 animate-spin mx-auto text-indigo-600 mb-3" />
                      <p className="text-gray-400">جاري تحميل الطلبات...</p>
                    </td>
                  </tr>
                ) : requests.length === 0 ? (
                  <tr>
                    <td colSpan={6} className="text-center py-12">
                      <Inbox className="w-12 h-12 mx-auto mb-3 text-gray-300" />
                      <p className="text-lg font-medium text-gray-500">لا توجد طلبات معلقة</p>
                    </td>
                  </tr>
                ) : (
                  requests.map((r) => (
                    <tr key={r.id} className="hover:bg-indigo-50/30 transition-colors">
                      <td className="px-6 py-4 font-semibold text-gray-900">#{r.id}</td>
                      <td className="px-6 py-4 font-bold text-indigo-700">{r.requestedName}</td>
                      <td className="px-6 py-4 text-gray-600">{r.requestingLocationName || '—'}</td>
                      <td className="px-6 py-4 text-gray-600">
                        {new Date(r.createdAt).toLocaleDateString('ar-EG')}
                      </td>
                      <td className="px-6 py-4">
                        <span
                          className={`px-3 py-1 rounded-full text-xs font-medium ${
                            r.status === 'APPROVED'
                              ? 'bg-green-100 text-green-800'
                              : r.status === 'FORWARDED'
                                ? 'bg-blue-100 text-blue-800'
                                : 'bg-yellow-100 text-yellow-800'
                          }`}
                        >
                          {r.status === 'PENDING'
                            ? 'قيد المراجعة'
                            : r.status === 'FORWARDED'
                              ? 'محول للرئيسي'
                              : r.status === 'APPROVED'
                                ? 'تمت الموافقة'
                                : r.status}
                        </span>
                      </td>
                      <td className="px-6 py-4">
                        <div className="flex justify-center gap-2">
                          {r.status !== 'APPROVED' && !isMainWarehouse && (
                            <Button
                              variant="outline"
                              size="sm"
                              onClick={() => handleForward(r.id)}
                              className="text-blue-600 border-blue-200 hover:bg-blue-50"
                            >
                              <ArrowRightCircle className="w-4 h-4 ml-1" />
                              تحويل للرئيسي
                            </Button>
                          )}
                          {r.status !== 'APPROVED' && isMainWarehouse && (
                            <Button
                              size="sm"
                              onClick={() => openEvaluate(r)}
                              className="bg-green-600 hover:bg-green-700 text-white"
                            >
                              تقييم وإضافة
                            </Button>
                          )}
                        </div>
                      </td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </CardContent>
        </Card>
      )}

      {showCreateDialog && (
        <CreateProductDialog
          initialName={selectedRequest?.requestedName || ''}
          title={evaluateMode ? 'تقييم وإضافة صنف' : 'إضافة صنف جديد'}
          submitLabel={evaluateMode ? 'اعتماد وإضافة للنظام' : 'حفظ المنتج'}
          onClose={() => {
            setShowCreateDialog(false);
            setSelectedRequest(null);
            setEvaluateMode(false);
          }}
          onSuccess={() => {
            if (evaluateMode) {
              handleDialogSuccess();
              toast.success('تم تقييم الطلب وإضافة الصنف إلى البيانات الرئيسية');
            } else {
              handleStandaloneCreateSuccess();
            }
          }}
          onSubmitCustom={
            evaluateMode && selectedRequest && resolvedLocationId
              ? async (data) => {
                  const result = await warehouseProductsApi.evaluateRequest(
                    resolvedLocationId,
                    selectedRequest.id,
                    buildEvaluatePayload(data)
                  );
                  if (!result.resolvedProductId) {
                    throw new Error('لم يتم ربط المنتج بالطلب');
                  }
                  return result.resolvedProductId;
                }
              : undefined
          }
        />
      )}
    </div>
  );
}
