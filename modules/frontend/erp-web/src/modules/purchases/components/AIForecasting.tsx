import { useEffect, useState } from 'react';
import {
  Brain,
  TrendingUp,
  AlertCircle,
  Package,
  Loader2,
  Info,
  Building2,
  FileText,
} from 'lucide-react';
import {
  supplierAPI,
  rfqAPI,
  purchaseOrderAPI,
  type Supplier,
  type RFQ,
  type PO,
} from '../services/api';

function getErrorMessage(err: any): string {
  if (typeof err === 'string') return err;
  return err?.message || err?.error || 'حدث خطأ غير متوقع';
}

export function AIForecasting() {
  const [suppliers, setSuppliers] = useState<Supplier[]>([]);
  const [rfqs, setRfqs] = useState<RFQ[]>([]);
  const [pos, setPos] = useState<PO[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    let cancelled = false;
    (async () => {
      try {
        setLoading(true);
        setError(null);
        const [s, r, p] = await Promise.all([
          supplierAPI.getAll().catch(() => [] as Supplier[]),
          rfqAPI.getAll().catch(() => [] as RFQ[]),
          purchaseOrderAPI.getAll().catch(() => [] as PO[]),
        ]);
        if (!cancelled) {
          setSuppliers(s);
          setRfqs(r);
          setPos(p);
        }
      } catch (err: any) {
        if (!cancelled) setError(getErrorMessage(err));
      } finally {
        if (!cancelled) setLoading(false);
      }
    })();
    return () => {
      cancelled = true;
    };
  }, []);

  const hasData = suppliers.length > 0 || rfqs.length > 0 || pos.length > 0;

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-gray-900 mb-2 flex items-center gap-2">
          <Brain className="w-7 h-7 text-purple-600" />
          التنبّؤ الذكي (AI)
        </h1>
        <p className="text-gray-600">
          توقّعات الطلب والتنبّؤ بمستويات المخزون بالذكاء الاصطناعي
        </p>
      </div>

      {/* Honest status banner */}
      <div className="bg-gradient-to-r from-purple-50 to-indigo-50 border border-purple-200 rounded-xl p-4">
        <div className="flex items-start gap-3">
          <Info className="w-5 h-5 text-purple-600 flex-shrink-0 mt-0.5" />
          <div>
            <p className="text-purple-900 font-medium mb-1">الخدمة قيد التطوير</p>
            <p className="text-purple-800 text-sm">
              خدمة التنبّؤ بالذكاء الاصطناعي غير مفعّلة حاليًا في الواجهة الخلفية. عند
              تجهيزها، ستعرض هذه الصفحة توقّعات استهلاك حقيقية مبنيّة على أوامر الشراء
              والمبيعات التاريخية. البيانات أدناه هي إحصاءات مباشرة من قاعدة البيانات فقط.
            </p>
          </div>
        </div>
      </div>

      {loading ? (
        <div className="flex flex-col items-center justify-center py-16 text-gray-400">
          <Loader2 className="w-10 h-10 animate-spin mb-3" />
          <p className="text-lg">جاري التحميل...</p>
        </div>
      ) : error ? (
        <div className="bg-white rounded-2xl shadow-lg p-10 text-center">
          <AlertCircle className="w-10 h-10 text-red-500 mx-auto mb-3" />
          <p className="text-lg font-medium text-gray-900">تعذّر تحميل البيانات</p>
          <p className="text-sm text-gray-500 mt-1">{error}</p>
        </div>
      ) : (
        <>
          {/* Real baseline stats */}
          <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
            <BaselineCard
              icon={<Building2 className="w-6 h-6 text-blue-600" />}
              bg="bg-blue-100"
              label="الموردون المتاحون للتنبّؤ"
              value={suppliers.length}
            />
            <BaselineCard
              icon={<FileText className="w-6 h-6 text-purple-600" />}
              bg="bg-purple-100"
              label="طلبات RFQ في السجل"
              value={rfqs.length}
            />
            <BaselineCard
              icon={<Package className="w-6 h-6 text-green-600" />}
              bg="bg-green-100"
              label="أوامر شراء في السجل"
              value={pos.length}
            />
          </div>

          {/* Placeholder for forecast charts */}
          <div className="bg-white rounded-2xl shadow-lg p-10 text-center">
            <div className="w-16 h-16 rounded-full bg-purple-100 mx-auto mb-4 flex items-center justify-center">
              <TrendingUp className="w-8 h-8 text-purple-600" />
            </div>
            <h3 className="text-lg font-semibold text-gray-900 mb-2">
              الرسوم البيانية للتنبّؤ ستظهر هنا
            </h3>
            <p className="text-sm text-gray-600 max-w-xl mx-auto">
              {hasData
                ? 'البيانات الحالية كافية لبناء نموذج تنبّؤ بسيط. سيتم تفعيل هذا القسم بمجرد نشر خدمة التنبّؤ على الواجهة الخلفية.'
                : 'لا توجد بيانات تاريخية كافية بعد. أنشئ أوامر شراء و RFQs لتمكين التنبّؤ لاحقًا.'}
            </p>
          </div>
        </>
      )}
    </div>
  );
}

function BaselineCard({
  icon,
  bg,
  label,
  value,
}: {
  icon: React.ReactNode;
  bg: string;
  label: string;
  value: number;
}) {
  return (
    <div className="bg-white rounded-2xl p-6 shadow-lg">
      <div className="flex items-center gap-3">
        <div className={`p-3 rounded-xl ${bg}`}>{icon}</div>
        <div>
          <div className="text-sm text-gray-600">{label}</div>
          <div className="text-2xl font-bold text-gray-900">{value}</div>
        </div>
      </div>
    </div>
  );
}
