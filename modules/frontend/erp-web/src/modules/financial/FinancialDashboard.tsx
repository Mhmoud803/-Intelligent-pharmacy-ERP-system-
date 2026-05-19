import React, { useState, useMemo } from 'react';
import { 
  TrendingUp, 
  ShoppingCart, 
  PackageMinus, 
  Wallet, 
  CheckCircle2,
  Clock,
  Calculator,
  FileText,
  Loader2,
  AlertCircle,
  Filter
} from 'lucide-react';

// --- TYPES ---
type TimeFilter = 'TODAY' | 'WEEK' | 'MONTH';
type KpiCategory = 'REVENUE' | 'COGS' | 'PURCHASE' | 'PROFIT' | null;
type TaxType = 'ALL' | '0' | '14';

interface Transaction {
  id: string;
  date: string;
  category: 'REVENUE' | 'COGS' | 'PURCHASE';
  type: string;
  amount: number;
  status: string;
  taxType: '0' | '14';
}

// --- MOCK DATA ---
const MOCK_TRANSACTIONS: Transaction[] = [
  // Today's Data
  { id: 'INV-1001', date: new Date().toISOString(), category: 'REVENUE', type: 'فاتورة مبيعات (POS)', amount: 1500.00, status: 'مُرحل إلى Odoo', taxType: '14' },
  { id: 'INV-1002', date: new Date().toISOString(), category: 'REVENUE', type: 'فاتورة مبيعات (POS)', amount: 450.00, status: 'مُرحل إلى Odoo', taxType: '0' },
  { id: 'COG-1001', date: new Date().toISOString(), category: 'COGS', type: 'تكلفة بضاعة مباعة', amount: 800.00, status: 'داخلي', taxType: '0' },
  { id: 'BILL-1001', date: new Date().toISOString(), category: 'PURCHASE', type: 'فاتورة مورد', amount: 5000.00, status: 'قيد المراجعة', taxType: '14' },
  
  // This Week's Data
  { id: 'INV-0990', date: new Date(Date.now() - 2 * 86400000).toISOString(), category: 'REVENUE', type: 'فاتورة مبيعات (POS)', amount: 3200.00, status: 'مُرحل إلى Odoo', taxType: '14' },
  { id: 'COG-0990', date: new Date(Date.now() - 2 * 86400000).toISOString(), category: 'COGS', type: 'تكلفة بضاعة مباعة', amount: 1600.00, status: 'داخلي', taxType: '0' },
  
  // This Month's Data
  { id: 'BILL-0980', date: new Date(Date.now() - 10 * 86400000).toISOString(), category: 'PURCHASE', type: 'فاتورة مورد', amount: 12000.00, status: 'مُرحل إلى Odoo', taxType: '0' },
  { id: 'INV-0980', date: new Date(Date.now() - 15 * 86400000).toISOString(), category: 'REVENUE', type: 'فاتورة مبيعات (POS)', amount: 8500.00, status: 'مُرحل إلى Odoo', taxType: '14' },
  { id: 'COG-0980', date: new Date(Date.now() - 15 * 86400000).toISOString(), category: 'COGS', type: 'تكلفة بضاعة مباعة', amount: 4200.00, status: 'داخلي', taxType: '0' },
];

const formatCurrency = (value: number) => {
  return new Intl.NumberFormat('ar-EG', { style: 'currency', currency: 'EGP', minimumFractionDigits: 2 }).format(value);
};

export default function FinancialDashboard() {
  // --- STATE ---
  const [timeFilter, setTimeFilter] = useState<TimeFilter>('TODAY');
  const [selectedKpi, setSelectedKpi] = useState<KpiCategory>(null);
  
  const [actualCash, setActualCash] = useState<string>('');
  const [isReconciliationPosted, setIsReconciliationPosted] = useState(false);

  const [taxFilter, setTaxFilter] = useState<TaxType>('ALL');
  const [isEInvoiceLoading, setIsEInvoiceLoading] = useState(false);
  const [isEInvoiceSuccess, setIsEInvoiceSuccess] = useState(false);

  // --- DERIVED DATA ---
  const filteredData = useMemo(() => {
    const now = new Date();
    return MOCK_TRANSACTIONS.filter(t => {
      const tDate = new Date(t.date);
      if (timeFilter === 'TODAY') {
        return tDate.toDateString() === now.toDateString();
      }
      if (timeFilter === 'WEEK') {
        const diff = (now.getTime() - tDate.getTime()) / (1000 * 3600 * 24);
        return diff <= 7;
      }
      if (timeFilter === 'MONTH') {
        return tDate.getMonth() === now.getMonth() && tDate.getFullYear() === now.getFullYear();
      }
      return true;
    });
  }, [timeFilter]);

  const kpis = useMemo(() => {
    let revenue = 0, cogs = 0, purchases = 0;
    filteredData.forEach(t => {
      if (t.category === 'REVENUE') revenue += t.amount;
      if (t.category === 'COGS') cogs += t.amount;
      if (t.category === 'PURCHASE') purchases += t.amount;
    });
    return { revenue, cogs, purchases, profit: revenue - cogs };
  }, [filteredData]);

  const tableData = useMemo(() => {
    return filteredData.filter(t => {
      if (selectedKpi === 'PROFIT' && t.category !== 'REVENUE' && t.category !== 'COGS') return false;
      if (selectedKpi && selectedKpi !== 'PROFIT' && t.category !== selectedKpi) return false;
      if (taxFilter !== 'ALL' && t.taxType !== taxFilter) return false;
      return true;
    });
  }, [filteredData, selectedKpi, taxFilter]);

  // --- HANDLERS ---
  const expectedCash = kpis.revenue;
  const variance = actualCash !== '' ? parseFloat(actualCash) - expectedCash : 0;

  const handlePostReconciliation = () => {
    if (!actualCash) return;
    setIsReconciliationPosted(true);
    setTimeout(() => setIsReconciliationPosted(false), 3000);
  };

  const handleEInvoice = () => {
    setIsEInvoiceLoading(true);
    setTimeout(() => {
      setIsEInvoiceLoading(false);
      setIsEInvoiceSuccess(true);
      setTimeout(() => setIsEInvoiceSuccess(false), 4000);
    }, 1500);
  };

  return (
    <div dir="rtl" className="min-h-screen bg-gray-50 p-6 font-sans text-gray-900 pb-20">
      
      {/* HEADER & GLOBAL TIME FILTER */}
      <div className="mb-8 flex flex-col md:flex-row items-start md:items-center justify-between gap-4">
        <div>
          <h1 className="text-3xl font-extrabold text-gray-800 flex items-center gap-3">
            <Calculator className="text-teal-600 h-8 w-8" />
            مركز السيطرة المالي التفاعلي
          </h1>
          <p className="text-gray-500 mt-2">
            انقر على المؤشرات للتصفية، وقم بإجراء تسويات نقدية فورية.
          </p>
        </div>
        
        <div className="flex bg-white p-1 rounded-xl shadow-sm border border-gray-200">
          {(['TODAY', 'WEEK', 'MONTH'] as TimeFilter[]).map(filter => (
            <button
              key={filter}
              onClick={() => setTimeFilter(filter)}
              className={`px-6 py-2 rounded-lg text-sm font-medium transition-all ${
                timeFilter === filter 
                  ? 'bg-teal-50 text-teal-700 shadow-sm' 
                  : 'text-gray-500 hover:bg-gray-50'
              }`}
            >
              {filter === 'TODAY' ? 'اليوم' : filter === 'WEEK' ? 'هذا الأسبوع' : 'هذا الشهر'}
            </button>
          ))}
        </div>
      </div>

      {/* PHASE 1: INTERACTIVE KPIs */}
      <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-6 mb-8">
        
        {/* Revenue */}
        <div 
          onClick={() => setSelectedKpi(selectedKpi === 'REVENUE' ? null : 'REVENUE')}
          className={`bg-white rounded-xl p-6 shadow-sm border-2 transition-all cursor-pointer hover:-translate-y-1 ${
            selectedKpi === 'REVENUE' ? 'border-teal-500 ring-4 ring-teal-50' : 'border-transparent hover:border-gray-200'
          }`}
        >
          <div className="flex justify-between items-start">
            <div>
              <p className="text-sm font-medium text-gray-500 mb-1">إجمالي المبيعات</p>
              <h3 className="text-2xl font-bold text-gray-800">{formatCurrency(kpis.revenue)}</h3>
            </div>
            <div className={`p-3 rounded-lg ${selectedKpi === 'REVENUE' ? 'bg-teal-50 text-teal-600' : 'bg-blue-50 text-blue-600'}`}>
              <TrendingUp size={24} />
            </div>
          </div>
        </div>

        {/* COGS */}
        <div 
          onClick={() => setSelectedKpi(selectedKpi === 'COGS' ? null : 'COGS')}
          className={`bg-white rounded-xl p-6 shadow-sm border-2 transition-all cursor-pointer hover:-translate-y-1 ${
            selectedKpi === 'COGS' ? 'border-teal-500 ring-4 ring-teal-50' : 'border-transparent hover:border-gray-200'
          }`}
        >
          <div className="flex justify-between items-start">
            <div>
              <p className="text-sm font-medium text-gray-500 mb-1">تكلفة البضاعة المباعة</p>
              <h3 className="text-2xl font-bold text-gray-800">{formatCurrency(kpis.cogs)}</h3>
            </div>
            <div className={`p-3 rounded-lg ${selectedKpi === 'COGS' ? 'bg-teal-50 text-teal-600' : 'bg-rose-50 text-rose-600'}`}>
              <PackageMinus size={24} />
            </div>
          </div>
        </div>

        {/* Purchases */}
        <div 
          onClick={() => setSelectedKpi(selectedKpi === 'PURCHASE' ? null : 'PURCHASE')}
          className={`bg-white rounded-xl p-6 shadow-sm border-2 transition-all cursor-pointer hover:-translate-y-1 ${
            selectedKpi === 'PURCHASE' ? 'border-teal-500 ring-4 ring-teal-50' : 'border-transparent hover:border-gray-200'
          }`}
        >
          <div className="flex justify-between items-start">
            <div>
              <p className="text-sm font-medium text-gray-500 mb-1">إجمالي المشتريات</p>
              <h3 className="text-2xl font-bold text-gray-800">{formatCurrency(kpis.purchases)}</h3>
            </div>
            <div className={`p-3 rounded-lg ${selectedKpi === 'PURCHASE' ? 'bg-teal-50 text-teal-600' : 'bg-amber-50 text-amber-600'}`}>
              <ShoppingCart size={24} />
            </div>
          </div>
        </div>

        {/* Net Profit */}
        <div 
          onClick={() => setSelectedKpi(selectedKpi === 'PROFIT' ? null : 'PROFIT')}
          className={`rounded-xl p-6 shadow-md border-2 transition-all cursor-pointer hover:-translate-y-1 relative overflow-hidden ${
            selectedKpi === 'PROFIT' 
              ? 'border-teal-600 bg-teal-50 ring-4 ring-teal-100' 
              : 'border-teal-200 bg-gradient-to-br from-teal-50 to-white'
          }`}
        >
          <div className="flex justify-between items-start relative z-10">
            <div>
              <p className="text-sm font-bold text-teal-800 mb-1">صافي الربح التقديري</p>
              <h3 className="text-3xl font-extrabold text-teal-900">{formatCurrency(kpis.profit)}</h3>
            </div>
            <div className="p-3 bg-teal-600 text-white rounded-lg shadow-sm">
              <Wallet size={24} />
            </div>
          </div>
        </div>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-8 mb-8">
        {/* PHASE 2: SHIFT CASH RECONCILIATION */}
        <div className="lg:col-span-1 bg-white rounded-xl shadow-sm border border-gray-100 p-6 flex flex-col">
          <h3 className="text-lg font-bold text-gray-800 mb-4 flex items-center gap-2">
            <Calculator className="text-blue-500" size={20} />
            تسوية درج النقدية
          </h3>
          
          <div className="space-y-4 flex-1">
            <div className="bg-gray-50 p-4 rounded-lg border border-gray-100">
              <p className="text-sm text-gray-500 mb-1">النقدية المتوقعة (مبيعات POS)</p>
              <p className="text-xl font-bold text-gray-800">{formatCurrency(expectedCash)}</p>
            </div>

            <div>
              <label className="block text-sm font-medium text-gray-700 mb-1">النقدية الفعلية بالدرج</label>
              <div className="relative">
                <input 
                  type="number" 
                  value={actualCash}
                  onChange={(e) => setActualCash(e.target.value)}
                  placeholder="أدخل المبلغ..."
                  className="w-full pl-10 pr-4 py-3 bg-white border border-gray-300 rounded-lg focus:ring-2 focus:ring-teal-500 focus:border-teal-500 transition-colors"
                />
                <span className="absolute left-3 top-3.5 text-gray-400 font-medium text-sm">ج.م</span>
              </div>
            </div>

            {actualCash !== '' && (
              <div className={`p-4 rounded-lg border flex items-center justify-between ${
                variance === 0 
                  ? 'bg-emerald-50 border-emerald-200' 
                  : variance > 0 
                    ? 'bg-blue-50 border-blue-200' 
                    : 'bg-rose-50 border-rose-200'
              }`}>
                <span className="font-medium text-sm">العجز أو الزيادة:</span>
                <span className={`font-bold text-lg ${
                  variance === 0 ? 'text-emerald-700' : variance > 0 ? 'text-blue-700' : 'text-rose-700'
                }`}>
                  {variance > 0 ? '+' : ''}{formatCurrency(variance)}
                </span>
              </div>
            )}
          </div>

          <button 
            onClick={handlePostReconciliation}
            disabled={actualCash === ''}
            className="w-full mt-6 bg-teal-600 hover:bg-teal-700 disabled:bg-gray-300 text-white font-medium py-3 rounded-lg transition-colors flex justify-center items-center gap-2"
          >
            {isReconciliationPosted ? (
              <><CheckCircle2 size={18} /> تم إنشاء قيد التسوية بنجاح</>
            ) : (
              'اعتماد وترحيل إلى Odoo'
            )}
          </button>
        </div>

        {/* PHASE 3: TAX COMPLIANCE & TRANSACTION TABLE */}
        <div className="lg:col-span-2 bg-white rounded-xl shadow-sm border border-gray-100 p-0 overflow-hidden flex flex-col">
          <div className="p-6 border-b border-gray-100 bg-gray-50/50">
            <div className="flex flex-col sm:flex-row justify-between items-start sm:items-center gap-4">
              <h3 className="text-lg font-bold text-gray-800 flex items-center gap-2">
                <FileText className="text-teal-600" size={20} />
                التحليل الضريبي وسجل الحركات
                {selectedKpi && <span className="text-xs bg-teal-100 text-teal-800 px-2 py-1 rounded-full font-medium ml-2">مفلتر</span>}
              </h3>

              <div className="flex items-center gap-3 w-full sm:w-auto">
                <div className="relative">
                  <Filter className="absolute right-3 top-2.5 text-gray-400" size={16} />
                  <select 
                    value={taxFilter}
                    onChange={(e) => setTaxFilter(e.target.value as TaxType)}
                    className="pl-4 pr-9 py-2 bg-white border border-gray-200 rounded-lg text-sm focus:ring-2 focus:ring-teal-500 appearance-none"
                  >
                    <option value="ALL">كل الضرائب</option>
                    <option value="0">أدوية معفاة 0%</option>
                    <option value="14">خاضع للقيمة المضافة 14%</option>
                  </select>
                </div>
                
                <button 
                  onClick={handleEInvoice}
                  disabled={isEInvoiceLoading}
                  className="bg-gray-900 hover:bg-black text-white px-4 py-2 rounded-lg text-sm font-medium transition-colors flex items-center gap-2 min-w-[200px] justify-center"
                >
                  {isEInvoiceLoading ? (
                    <><Loader2 className="animate-spin" size={16} /> جاري التجهيز...</>
                  ) : isEInvoiceSuccess ? (
                    <><CheckCircle2 className="text-emerald-400" size={16} /> جاهز للإرسال (ETA)</>
                  ) : (
                    'تجهيز ملف الفاتورة الإلكترونية'
                  )}
                </button>
              </div>
            </div>
          </div>

          <div className="overflow-x-auto flex-1">
            <table className="w-full text-right">
              <thead className="bg-white border-b border-gray-100">
                <tr>
                  <th className="px-6 py-4 text-xs font-semibold text-gray-500 uppercase tracking-wider">التاريخ</th>
                  <th className="px-6 py-4 text-xs font-semibold text-gray-500 uppercase tracking-wider">النوع</th>
                  <th className="px-6 py-4 text-xs font-semibold text-gray-500 uppercase tracking-wider">الضريبة</th>
                  <th className="px-6 py-4 text-xs font-semibold text-gray-500 uppercase tracking-wider">المبلغ</th>
                  <th className="px-6 py-4 text-xs font-semibold text-gray-500 uppercase tracking-wider">الحالة</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-gray-50 bg-white">
                {tableData.length > 0 ? (
                  tableData.map((trx, i) => (
                    <tr key={i} className="hover:bg-gray-50 transition-colors">
                      <td className="px-6 py-4 whitespace-nowrap text-sm text-gray-500">
                        {new Date(trx.date).toLocaleDateString('ar-EG')}
                      </td>
                      <td className="px-6 py-4 whitespace-nowrap font-medium text-gray-800">{trx.type}</td>
                      <td className="px-6 py-4 whitespace-nowrap">
                        <span className={`inline-flex px-2 py-1 rounded text-xs font-medium ${
                          trx.taxType === '14' ? 'bg-purple-50 text-purple-700 border border-purple-100' : 'bg-gray-100 text-gray-600'
                        }`}>
                          {trx.taxType}%
                        </span>
                      </td>
                      <td className="px-6 py-4 whitespace-nowrap font-bold">
                        <span className={trx.category === 'COGS' || trx.category === 'PURCHASE' ? 'text-rose-600' : 'text-emerald-600'}>
                          {trx.category === 'COGS' || trx.category === 'PURCHASE' ? '-' : '+'}{formatCurrency(trx.amount)}
                        </span>
                      </td>
                      <td className="px-6 py-4 whitespace-nowrap">
                        <span className={`inline-flex items-center gap-1.5 text-xs font-medium ${
                          trx.status === 'مُرحل إلى Odoo' ? 'text-emerald-600' : 'text-amber-600'
                        }`}>
                          {trx.status === 'مُرحل إلى Odoo' ? <CheckCircle2 size={14} /> : <Clock size={14} />}
                          {trx.status}
                        </span>
                      </td>
                    </tr>
                  ))
                ) : (
                  <tr>
                    <td colSpan={5} className="px-6 py-12 text-center text-gray-500">
                      <AlertCircle className="mx-auto h-8 w-8 text-gray-300 mb-2" />
                      لا توجد حركات مالية تطابق المعايير المحددة.
                    </td>
                  </tr>
                )}
              </tbody>
            </table>
          </div>
        </div>
      </div>
    </div>
  );
}
