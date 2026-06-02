import React, { useState, useRef, useEffect, useCallback } from 'react';
import { 
  Search, 
  Plus, 
  Minus, 
  Trash2, 
  ShoppingCart, 
  CreditCard, 
  Loader2, 
  LogOut, 
  FileText, 
  Calendar, 
  MapPin, 
  Eye, 
  X, 
  Printer, 
  Receipt 
} from 'lucide-react';
import apiClient from '../inventory/lib/api/client';
import { toast } from 'sonner';
import { logMissingItem, createPosDemandAlert } from '../inventory/lib/api/missing-items';
import { useAuth } from '../auth/AuthContext';

type Product = {
  productId: string;
  name: string;
  barcode: string;
  sellingPrice: number;
  availableStock: number;
};

type CartItem = Product & {
  quantity: number;
};

type PosInvoiceItem = {
  saleItemId: number;
  productId: string;
  productName: string;
  quantitySold: number;
  unitPrice: number;
  discount: number | null;
  lineTotal: number;
};

type PosInvoice = {
  saleId: number;
  locationName: string;
  paymentMethod: string;
  status: string;
  totalAmount: number;
  discount: number;
  netAmount: number;
  transactionTimestamp: string;
  items: PosInvoiceItem[];
};

// Reusable currency formatting utility function
export const formatEGP = (amount: number) => {
  return new Intl.NumberFormat('ar-EG', {
    style: 'currency',
    currency: 'EGP',
  }).format(amount);
};

export default function PosScreen() {
  const { locationId: activeLocationId, token } = useAuth();
  const [cart, setCart] = useState<CartItem[]>([]);
  const [searchQuery, setSearchQuery] = useState('');
  const [isSearchFocused, setIsSearchFocused] = useState(false);
  const [searchResults, setSearchResults] = useState<Product[]>([]);
  
  const searchInputRef = useRef<HTMLInputElement>(null);
  const searchContainerRef = useRef<HTMLDivElement>(null);
  
  const [quickProducts, setQuickProducts] = useState<Product[]>([]);
  const [isCheckoutLoading, setIsCheckoutLoading] = useState(false);

  // Missing Item Modal State
  const [isMissingModalOpen, setIsMissingModalOpen] = useState(false);
  const [missingName, setMissingName] = useState('');
  const [missingQty, setMissingQty] = useState(1);
  const [isSubmittingMissing, setIsSubmittingMissing] = useState(false);

  // Invoice History States
  const [activeTab, setActiveTab] = useState<'sales' | 'invoices'>('sales');
  const [invoices, setInvoices] = useState<PosInvoice[]>([]);
  const [isInvoicesLoading, setIsInvoicesLoading] = useState(false);
  const [selectedInvoice, setSelectedInvoice] = useState<PosInvoice | null>(null);

  // Handle Outside Click for Search Dropdown
  useEffect(() => {
    const handleClickOutside = (event: MouseEvent) => {
      if (searchContainerRef.current && !searchContainerRef.current.contains(event.target as Node)) {
        setIsSearchFocused(false);
      }
    };
    document.addEventListener('mousedown', handleClickOutside);
    return () => {
      document.removeEventListener('mousedown', handleClickOutside);
    };
  }, []);

  // Keep focus on the search bar for hardware scanners
  useEffect(() => {
    if (activeTab === 'sales' && !isMissingModalOpen) {
      searchInputRef.current?.focus();
    }
  }, [activeTab, isMissingModalOpen]);

  const fetchProducts = useCallback(async (query: string = '') => {
    if (!activeLocationId) return [];
    try {
      const response = await apiClient.get(`/inventory/pos-products/search?query=${encodeURIComponent(query)}&locationId=${activeLocationId}`);
      // Spring Data Page object returns data in .content
      return response.data?.content || response.data || [];
    } catch (error) {
      console.error('Error fetching products:', error);
      return [];
    }
  }, []);

  // Fetch quick products on mount
  useEffect(() => {
    fetchProducts('').then(products => setQuickProducts(products));
  }, [fetchProducts]);

  // Autocomplete fetch effect
  useEffect(() => {
    const timer = setTimeout(() => {
      if (searchQuery.trim() !== '') {
        fetchProducts(searchQuery).then(setSearchResults);
      } else {
        setSearchResults([]);
      }
    }, 200); // 200ms debounce
    return () => clearTimeout(timer);
  }, [searchQuery, fetchProducts]);

  // Fetch Invoices Callback
  const fetchInvoices = useCallback(async () => {
    if (!activeLocationId) return;
    setIsInvoicesLoading(true);
    try {
      const response = await apiClient.get(`/pos/checkout?locationId=${activeLocationId}`);
      setInvoices(response.data || []);
    } catch (error) {
      console.error('Error fetching invoices:', error);
      toast.error('حدث خطأ أثناء تحميل سجل الفواتير');
    } finally {
      setIsInvoicesLoading(false);
    }
  }, []);

  // Load Invoices when tab changes
  useEffect(() => {
    if (activeTab === 'invoices') {
      fetchInvoices();
    }
  }, [activeTab, fetchInvoices]);

  const handleLogout = () => {
    localStorage.removeItem('jwt_token');
    localStorage.removeItem('jwt_roles');
    window.location.href = '/login';
  };

  const handleSearchKeydown = async (e: React.KeyboardEvent<HTMLInputElement>) => {
    if (e.key === 'Enter' && searchQuery.trim() !== '') {
      const query = searchQuery.trim();
      
      const products = await fetchProducts(query);
      
      // Exact barcode match first, then fallback to first result
      const product = products.find((p: Product) => p.barcode === query) || products[0];

      if (product) {
        addToCart(product);
        setSearchQuery(''); // Instantly clear for next scan
        setIsSearchFocused(false);
      } else {
        toast.error('المنتج غير موجود! سيتم فتح نافذة لتسجيله كنواقص.', { duration: 4000 });
        setMissingName(query);
        setMissingQty(1);
        setIsMissingModalOpen(true);
        setSearchQuery('');
        setIsSearchFocused(false);
      }
    }
  };

  const submitMissingItem = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!missingName.trim()) return;
    
    setIsSubmittingMissing(true);
    try {
      await logMissingItem(missingName, missingQty);
      toast.success('تم تسجيل الصنف غير المسجل بنجاح وإرساله للمخزن');
      setIsMissingModalOpen(false);
    } catch (error) {
      toast.error('حدث خطأ أثناء تسجيل النواقص');
    } finally {
      setIsSubmittingMissing(false);
    }
  };

  const handleSelectFromDropdown = (product: Product) => {
    addToCart(product);
    setSearchQuery('');
    setIsSearchFocused(false);
    searchInputRef.current?.focus(); // Return focus to input for next scan
  };

  const addToCart = (product: Product) => {
    setCart((prev) => {
      const existing = prev.find((item) => item.productId === product.productId);
      if (existing) {
        if (existing.quantity >= product.availableStock) {
          toast.warning(`الكمية المطلوبة تتجاوز المخزون المتوفر (${product.availableStock})`);
          // Trigger POS Urgent Alert
          createPosDemandAlert(product.productId, existing.quantity + 1 - product.availableStock).catch(console.error);
          return prev;
        }
        return prev.map((item) =>
          item.productId === product.productId ? { ...item, quantity: item.quantity + 1 } : item
        );
      }
      
      if (product.availableStock <= 0) {
        toast.warning('هذا المنتج غير متوفر حالياً');
        // Trigger POS Urgent Alert
        createPosDemandAlert(product.productId, 1).catch(console.error);
        return prev;
      }
      return [...prev, { ...product, quantity: 1 }];
    });
  };

  const updateQuantity = (id: string, delta: number) => {
    setCart((prev) =>
      prev
        .map((item) => {
          if (item.productId === id) {
            const newQty = item.quantity + delta;
            if (newQty > item.availableStock) {
              toast.warning(`الكمية المطلوبة تتجاوز المخزون المتوفر (${item.availableStock})`);
              // Trigger POS Urgent Alert
              createPosDemandAlert(item.productId, newQty - item.availableStock).catch(console.error);
              return item;
            }
            return { ...item, quantity: newQty };
          }
          return item;
        })
        .filter((item) => item.quantity > 0)
    );
  };

  const removeFromCart = (id: string) => {
    setCart((prev) => prev.filter((item) => item.productId !== id));
  };

  const handleCheckout = async () => {
    if (cart.length === 0) return;
    setIsCheckoutLoading(true);

    try {
      const payload = {
        paymentMethod: "CASH",
        locationId: activeLocationId,
        items: cart.map(item => ({
          productId: item.productId,
          quantity: Number(item.quantity)
        }))
      };

      await apiClient.post('/pos/checkout', payload);
      
      toast.success('تمت عملية البيع بنجاح');
      setCart([]);
      
      // Refresh quick products stock after successful checkout
      fetchProducts('').then(products => setQuickProducts(products));
      // Refresh invoice history as well
      fetchInvoices();
      
      // Focus back to search bar for next customer
      setTimeout(() => searchInputRef.current?.focus(), 100);
      
    } catch (error: any) {
      if (error.response?.data?.message) {
        toast.error(`خطأ: ${error.response.data.message}`, {
          duration: 5000,
        });
      } else {
        toast.error('حدث خطأ أثناء عملية الدفع');
      }
    } finally {
      setIsCheckoutLoading(false);
    }
  };

  const grandTotal = cart.reduce((total, item) => total + item.sellingPrice * item.quantity, 0);

  // The dropdown lists the searchResults if typing, or quickProducts if empty
  const dropdownItems = searchQuery.trim() !== '' ? searchResults : quickProducts;

  return (
    <div dir="rtl" className="flex flex-col h-screen w-full bg-gray-50 text-gray-800 font-sans overflow-hidden">
      {!activeLocationId && (
        <div className="absolute inset-0 bg-white/90 z-50 flex items-center justify-center backdrop-blur-sm">
          <div className="bg-white p-8 rounded-2xl shadow-2xl text-center max-w-md">
            <div className="w-16 h-16 bg-red-100 rounded-full flex items-center justify-center mx-auto mb-4 text-red-600">
              <MapPin className="w-8 h-8" />
            </div>
            <h2 className="text-2xl font-bold text-gray-800 mb-2">خطأ في تحديد الموقع</h2>
            <p className="text-gray-600 mb-6">يرجى تسجيل الدخول بحساب مرتبط بفرع معين لاستخدام نظام نقاط البيع.</p>
            <button onClick={handleLogout} className="px-6 py-3 bg-teal-600 hover:bg-teal-700 text-white rounded-xl font-bold transition-all shadow-md">
              العودة لتسجيل الدخول
            </button>
          </div>
        </div>
      )}
      
      
      {/* Top Header Bar */}
      <header className="w-full bg-white border-b border-gray-200 px-6 py-4 flex justify-between items-center shadow-sm z-20">
        <div className="flex items-center gap-6">
          <div className="flex items-center gap-3 text-teal-700">
            <ShoppingCart className="w-7 h-7" />
            <h1 className="text-xl font-bold">
              نقطة البيع (POS) <span className="text-gray-400 font-normal hidden md:inline"> - نظام إدارة الصيدلية الذكي</span>
            </h1>
          </div>

          {/* Premium Tab Toggles */}
          <div className="flex bg-gray-100 p-1 rounded-xl shadow-inner">
            <button
              onClick={() => setActiveTab('sales')}
              className={`px-5 py-2 rounded-lg font-bold text-sm transition-all duration-200 ${
                activeTab === 'sales'
                  ? 'bg-white text-teal-700 shadow-sm transform scale-105'
                  : 'text-gray-500 hover:text-teal-700'
              }`}
            >
              شاشة المبيعات
            </button>
            <button
              onClick={() => setActiveTab('invoices')}
              className={`px-5 py-2 rounded-lg font-bold text-sm transition-all duration-200 flex items-center gap-2 ${
                activeTab === 'invoices'
                  ? 'bg-white text-teal-700 shadow-sm transform scale-105'
                  : 'text-gray-500 hover:text-teal-700'
              }`}
            >
              <FileText className="w-4 h-4" />
              سجل الفواتير
            </button>
          </div>
        </div>

        <button
          onClick={handleLogout}
          className="flex items-center gap-2 px-4 py-2 rounded-lg text-red-600 hover:bg-red-50 transition-colors font-semibold"
        >
          تسجيل الخروج
          <LogOut className="w-5 h-5" />
        </button>
      </header>

      {/* Conditional Layout Rendering */}
      {activeTab === 'sales' ? (
        /* Main Split Layout */
        <div className="flex flex-1 overflow-hidden">
          
          {/* Right Column: Search & Quick Selection (2/3 width) */}
          <div className="w-2/3 h-full flex flex-col p-6 border-l border-gray-200">
            
            {/* Search Bar - Interactive Autocomplete */}
            <div ref={searchContainerRef} className="relative mb-8">
              <div className="relative shadow-sm rounded-xl overflow-hidden z-30">
                <div className="absolute inset-y-0 right-0 flex items-center pr-4 pointer-events-none">
                  <Search className="w-6 h-6 text-gray-400" />
                </div>
                <input
                  ref={searchInputRef}
                  type="text"
                  value={searchQuery}
                  onChange={(e) => setSearchQuery(e.target.value)}
                  onKeyDown={handleSearchKeydown}
                  onFocus={() => setIsSearchFocused(true)}
                  placeholder="البحث بالاسم أو الباركود... (اضغط Enter للإضافة)"
                  className="w-full py-4 pr-12 pl-4 text-xl border-2 border-gray-200 rounded-xl focus:outline-none focus:border-teal-500 focus:ring-4 focus:ring-teal-100 transition-all bg-white"
                />
              </div>

              {/* Dropdown Menu */}
              {isSearchFocused && dropdownItems.length > 0 && (
                <div className="absolute top-full left-0 right-0 mt-2 bg-white rounded-xl shadow-lg border border-gray-100 z-50 max-h-80 overflow-y-auto">
                  <ul className="py-2">
                    {dropdownItems.map((product) => (
                      <li key={product.productId}>
                        <button
                          onMouseDown={() => handleSelectFromDropdown(product)}
                          className="w-full text-right px-6 py-3 hover:bg-teal-50 flex justify-between items-center transition-colors border-b border-gray-50 last:border-0"
                        >
                          <div className="flex flex-col gap-1">
                            <span className="font-semibold text-gray-800">{product.name}</span>
                            <span className="text-xs text-gray-500 font-mono">{product.barcode}</span>
                          </div>
                          <div className="flex flex-col items-end gap-1">
                            <span className="text-teal-700 font-bold">{formatEGP(product.sellingPrice)}</span>
                            <span className={`text-xs ${product.availableStock > 0 ? 'text-green-600' : 'text-red-500'}`}>
                              المخزون: {product.availableStock}
                            </span>
                          </div>
                        </button>
                      </li>
                    ))}
                  </ul>
                </div>
              )}
              
              {isSearchFocused && searchQuery.trim() !== '' && dropdownItems.length === 0 && (
                <div className="absolute top-full left-0 right-0 mt-2 bg-white rounded-xl shadow-lg border border-gray-100 z-50 p-6 text-center">
                  <div className="text-gray-500 mb-3">لا توجد نتائج مطابقة لـ "{searchQuery}"</div>
                  <button
                    onMouseDown={(e) => {
                      e.preventDefault();
                      setMissingName(searchQuery);
                      setMissingQty(1);
                      setIsMissingModalOpen(true);
                      setSearchQuery('');
                      setIsSearchFocused(false);
                    }}
                    className="px-4 py-2 bg-teal-50 text-teal-700 hover:bg-teal-100 rounded-lg font-bold text-sm transition-colors border border-teal-200"
                  >
                    تسجيل كنواقص غير مسجلة
                  </button>
                </div>
              )}
            </div>

            {/* Quick Selection Grid */}
            <div className="flex-1 overflow-y-auto pr-2">
              <h2 className="text-lg font-semibold text-gray-700 mb-4">المنتجات السريعة</h2>
              {quickProducts.length === 0 ? (
                <div className="text-gray-400 text-center py-10">لا توجد منتجات متاحة حالياً</div>
              ) : (
                <div className="grid grid-cols-2 md:grid-cols-3 xl:grid-cols-4 gap-4">
                  {quickProducts.map((product) => (
                    <button
                      key={product.productId}
                      onClick={() => addToCart(product)}
                      className="bg-white p-4 rounded-xl border border-gray-100 shadow-sm hover:shadow-md hover:border-teal-300 transition-all flex flex-col items-center justify-center gap-2 text-center group"
                    >
                      <div className="w-12 h-12 bg-teal-50 rounded-full flex items-center justify-center text-teal-600 group-hover:bg-teal-100 transition-colors">
                        <Plus className="w-6 h-6" />
                      </div>
                      <span className="font-semibold text-gray-800 line-clamp-2">{product.name}</span>
                      <span className="text-teal-600 font-bold">{formatEGP(product.sellingPrice)}</span>
                      <span className="text-xs text-gray-400 mt-1">المخزون: {product.availableStock}</span>
                    </button>
                  ))}
                </div>
              )}
            </div>
          </div>

          {/* Left Column: Cart / Invoice Panel (1/3 width) */}
          <div className="w-1/3 h-full bg-white flex flex-col shadow-xl z-10 relative border-r border-gray-100">
            <div className="p-6 bg-teal-50 border-b border-teal-100">
              <h2 className="text-xl font-bold text-teal-800">الفاتورة الحالية</h2>
            </div>

            {/* Cart Items List */}
            <div className="flex-1 overflow-y-auto p-4">
              {cart.length === 0 ? (
                <div className="h-full flex flex-col items-center justify-center text-gray-400 gap-4">
                  <ShoppingCart className="w-16 h-16 opacity-20" />
                  <p className="text-lg">الفاتورة فارغة، قم بمسح منتج للبدء.</p>
                </div>
              ) : (
                <ul className="space-y-3">
                  {cart.map((item) => (
                    <li key={item.productId} className="p-4 rounded-lg border border-gray-100 bg-gray-50 flex flex-col gap-3">
                      <div className="flex justify-between items-start">
                        <span className="font-bold text-gray-800">{item.name}</span>
                        <button onClick={() => removeFromCart(item.productId)} className="text-red-400 hover:text-red-600 p-1">
                          <Trash2 className="w-5 h-5" />
                        </button>
                      </div>
                      
                      <div className="flex justify-between items-center mt-2">
                        <div className="flex items-center gap-3 bg-white border border-gray-200 rounded-lg p-1 shadow-sm">
                          <button 
                            onClick={() => updateQuantity(item.productId, 1)}
                            className="w-8 h-8 flex items-center justify-center text-teal-600 hover:bg-teal-50 rounded-md transition-colors"
                          >
                            <Plus className="w-4 h-4" />
                          </button>
                          <span className="font-semibold w-6 text-center">{item.quantity}</span>
                          <button 
                            onClick={() => updateQuantity(item.productId, -1)}
                            className="w-8 h-8 flex items-center justify-center text-teal-600 hover:bg-teal-50 rounded-md transition-colors"
                          >
                            <Minus className="w-4 h-4" />
                          </button>
                        </div>
                        
                        <div className="text-left">
                          <div className="text-xs text-gray-500 mb-1">{formatEGP(item.sellingPrice)} للوحدة</div>
                          <div className="font-bold text-lg text-teal-700">
                            {formatEGP(item.sellingPrice * item.quantity)}
                          </div>
                        </div>
                      </div>
                    </li>
                  ))}
                </ul>
              )}
            </div>

            {/* Checkout Area */}
            <div className="p-6 bg-white border-t border-gray-200 shadow-[0_-10px_40px_-15px_rgba(0,0,0,0.1)]">
              <div className="flex justify-between items-end mb-6">
                <span className="text-xl text-gray-600 font-semibold">الإجمالي الكلي</span>
                <span className="text-4xl font-black text-teal-700">
                  {formatEGP(grandTotal)}
                </span>
              </div>

              <button
                onClick={handleCheckout}
                disabled={cart.length === 0 || isCheckoutLoading}
                className={`w-full py-5 rounded-2xl flex items-center justify-center gap-3 text-2xl font-bold transition-all duration-200
                  ${cart.length > 0 && !isCheckoutLoading
                    ? 'bg-teal-500 hover:bg-teal-600 text-white shadow-lg hover:shadow-teal-500/40 hover:-translate-y-1' 
                    : 'bg-gray-200 text-gray-400 cursor-not-allowed'
                  }`}
              >
                {isCheckoutLoading ? (
                  <Loader2 className="w-8 h-8 animate-spin" />
                ) : (
                  <CreditCard className="w-8 h-8" />
                )}
                {isCheckoutLoading ? 'جاري الدفع...' : 'إتمام البيع والدفع'}
              </button>
            </div>
          </div>
        </div>
      ) : (
        /* Invoices History Layout */
        <div className="flex flex-1 overflow-hidden">
          
          {/* Main Invoices List (2/3 width) */}
          <div className="w-2/3 h-full flex flex-col p-6 border-l border-gray-200 overflow-y-auto">
            <div className="flex justify-between items-center mb-6">
              <h2 className="text-2xl font-bold text-gray-800 flex items-center gap-2">
                <Receipt className="w-7 h-7 text-teal-600" />
                سجل فواتير المبيعات
              </h2>
              <button 
                onClick={fetchInvoices}
                className="px-4 py-2 bg-teal-550 hover:bg-teal-50 border border-teal-200 text-teal-700 rounded-xl text-sm font-bold transition-all duration-200 shadow-sm flex items-center gap-1.5"
              >
                تحديث السجل
              </button>
            </div>

            {isInvoicesLoading ? (
              <div className="flex-1 flex flex-col items-center justify-center text-gray-500 gap-3">
                <Loader2 className="w-10 h-10 animate-spin text-teal-600" />
                <span className="font-semibold text-lg">جاري تحميل الفواتير...</span>
              </div>
            ) : invoices.length === 0 ? (
              <div className="flex-1 flex flex-col items-center justify-center text-gray-400 gap-4">
                <FileText className="w-20 h-20 opacity-20 text-teal-800" />
                <p className="text-xl font-medium">لا توجد فواتير مبيعات مسجلة حتى الآن.</p>
              </div>
            ) : (
              <div className="bg-white rounded-2xl border border-gray-100 shadow-sm overflow-hidden">
                <table className="w-full text-right border-collapse">
                  <thead>
                    <tr className="bg-teal-50/50 border-b border-gray-200">
                      <th className="px-6 py-4 font-bold text-teal-850 text-sm">رقم الفاتورة</th>
                      <th className="px-6 py-4 font-bold text-teal-850 text-sm">التاريخ والوقت</th>
                      <th className="px-6 py-4 font-bold text-teal-850 text-sm">الفرع</th>
                      <th className="px-6 py-4 font-bold text-teal-850 text-sm">عدد الأصناف</th>
                      <th className="px-6 py-4 font-bold text-teal-850 text-sm">طريقة الدفع</th>
                      <th className="px-6 py-4 font-bold text-teal-850 text-sm">المبلغ الإجمالي</th>
                      <th className="px-6 py-4 font-bold text-teal-850 text-sm text-center">الإجراءات</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-gray-100">
                    {invoices.map((invoice) => {
                      const totalItemsCount = invoice.items.reduce((sum, item) => sum + item.quantitySold, 0);
                      return (
                        <tr 
                          key={invoice.saleId}
                          className={`hover:bg-teal-50/20 transition-colors cursor-pointer ${
                            selectedInvoice?.saleId === invoice.saleId ? 'bg-teal-50/40 font-semibold' : ''
                          }`}
                          onClick={() => setSelectedInvoice(invoice)}
                        >
                          <td className="px-6 py-4 font-bold text-teal-700">
                            #INV-{String(invoice.saleId).padStart(4, '0')}
                          </td>
                          <td className="px-6 py-4 text-sm text-gray-600 font-mono">
                            {new Date(invoice.transactionTimestamp).toLocaleString('ar-EG', {
                              year: 'numeric',
                              month: '2-digit',
                              day: '2-digit',
                              hour: '2-digit',
                              minute: '2-digit',
                              hour12: true
                            })}
                          </td>
                          <td className="px-6 py-4 text-sm text-gray-600">
                            <span className="flex items-center gap-1.5">
                              <MapPin className="w-4 h-4 text-teal-600 shrink-0" />
                              {invoice.locationName}
                            </span>
                          </td>
                          <td className="px-6 py-4 text-sm text-gray-800">
                            {totalItemsCount} {totalItemsCount === 1 ? 'صنف واحد' : 'أصناف'}
                          </td>
                          <td className="px-6 py-4 text-sm">
                            <span className="px-3 py-1 bg-teal-50 text-teal-700 rounded-full font-bold text-xs">
                              {invoice.paymentMethod === 'CASH' ? 'نقدي' : 'بطاقة'}
                            </span>
                          </td>
                          <td className="px-6 py-4 font-black text-teal-800 text-lg font-mono">
                            {formatEGP(invoice.netAmount)}
                          </td>
                          <td className="px-6 py-4 text-center" onClick={(e) => e.stopPropagation()}>
                            <button 
                              onClick={() => setSelectedInvoice(invoice)}
                              className="px-3.5 py-1.5 bg-teal-600 hover:bg-teal-700 text-white rounded-lg text-xs font-bold transition-all shadow-sm flex items-center gap-1.5 mx-auto"
                            >
                              <Eye className="w-3.5 h-3.5" />
                              عرض التفاصيل
                            </button>
                          </td>
                        </tr>
                      );
                    })}
                  </tbody>
                </table>
              </div>
            )}
          </div>

          {/* Receipt Panel / Right Side (1/3 width) */}
          <div className="w-1/3 h-full bg-white flex flex-col shadow-2xl z-10 border-r border-gray-200 overflow-hidden">
            {selectedInvoice ? (
              <div className="h-full flex flex-col">
                
                {/* Panel Header */}
                <div className="p-6 bg-teal-50 border-b border-teal-100 flex justify-between items-center">
                  <div className="flex items-center gap-2 text-teal-800">
                    <Receipt className="w-6 h-6" />
                    <h3 className="text-lg font-bold">فاتورة مبيعات #INV-{String(selectedInvoice.saleId).padStart(4, '0')}</h3>
                  </div>
                  <button 
                    onClick={() => setSelectedInvoice(null)}
                    className="p-1.5 hover:bg-teal-100 rounded-lg text-teal-800 transition-colors"
                  >
                    <X className="w-5 h-5" />
                  </button>
                </div>

                {/* Thermal Receipt Body */}
                <div className="flex-1 overflow-y-auto p-6 space-y-6">
                  <div className="border-2 border-dashed border-gray-300 rounded-3xl p-6 bg-gray-50/50 shadow-inner space-y-6">
                    
                    {/* Invoice Meta */}
                    <div className="text-center pb-5 border-b border-dashed border-gray-300 space-y-2">
                      <h4 className="font-extrabold text-2xl text-teal-800">نظام الصيدلية الذكي</h4>
                      <p className="text-sm text-gray-500 font-semibold">{selectedInvoice.locationName}</p>
                      <div className="flex justify-center items-center gap-2 text-xs text-gray-400 font-mono">
                        <Calendar className="w-3.5 h-3.5" />
                        <span>{new Date(selectedInvoice.transactionTimestamp).toLocaleString('ar-EG')}</span>
                      </div>
                    </div>

                    {/* Table items details */}
                    <div className="space-y-4">
                      <h5 className="font-bold text-gray-700 text-sm border-b border-gray-100 pb-2">تفاصيل المنتجات والأصناف</h5>
                      <ul className="divide-y divide-gray-100">
                        {selectedInvoice.items.map((item) => (
                          <li key={item.saleItemId} className="py-3 flex justify-between items-start text-sm">
                            <div className="flex flex-col gap-0.5">
                              <span className="font-bold text-gray-800">{item.productName}</span>
                              <span className="text-xs text-gray-500 font-semibold">
                                {item.quantitySold} وحدات × {formatEGP(item.unitPrice)}
                              </span>
                            </div>
                            <span className="font-bold text-teal-800 font-mono text-base pt-0.5">
                              {formatEGP(item.lineTotal)}
                            </span>
                          </li>
                        ))}
                      </ul>
                    </div>

                    {/* Financial Summary */}
                    <div className="border-t border-dashed border-gray-300 pt-5 space-y-2.5">
                      <div className="flex justify-between text-sm text-gray-500 font-semibold">
                        <span>إجمالي وحدات المباعة</span>
                        <span>{selectedInvoice.items.reduce((sum, item) => sum + item.quantitySold, 0)} وحدات</span>
                      </div>
                      <div className="flex justify-between text-sm text-gray-500 font-semibold">
                        <span>طريقة الدفع المسجلة</span>
                        <span className="font-bold text-gray-700">{selectedInvoice.paymentMethod === 'CASH' ? 'دفع نقدي' : 'بطاقة ائتمان'}</span>
                      </div>
                      <div className="flex justify-between text-sm text-gray-500 font-semibold">
                        <span>حالة المعاملة</span>
                        <span className="px-2.5 py-0.5 bg-green-50 text-green-700 font-bold text-xs rounded-full border border-green-200">
                          مدفوع بالكامل
                        </span>
                      </div>
                      
                      <div className="flex justify-between pt-4 border-t border-gray-200">
                        <span className="text-lg font-bold text-gray-800">صافي قيمة المبيعات</span>
                        <span className="text-3xl font-black text-teal-700 font-mono">
                          {formatEGP(selectedInvoice.netAmount)}
                        </span>
                      </div>
                    </div>
                  </div>
                </div>

                {/* Print Invoice Button */}
                <div className="p-6 border-t border-gray-200 bg-white">
                  <button 
                    onClick={() => window.print()}
                    className="w-full py-4.5 bg-teal-600 hover:bg-teal-700 text-white rounded-2xl font-bold flex items-center justify-center gap-2 shadow-lg hover:shadow-teal-600/30 transition-all duration-200"
                  >
                    <Printer className="w-5 h-5" />
                    طباعة الفاتورة والوصل
                  </button>
                </div>

              </div>
            ) : (
              <div className="h-full flex flex-col items-center justify-center text-gray-400 p-8 text-center gap-4">
                <Receipt className="w-20 h-20 opacity-20 text-teal-800" />
                <div>
                  <h3 className="font-bold text-lg text-gray-700 mb-1">لم يتم اختيار أي فاتورة</h3>
                  <p className="text-sm">اضغط على زر "عرض التفاصيل" لأي فاتورة في القائمة لعرض أصنافها وتفاصيل أسعارها وإجمالي مبيعاتها هنا.</p>
                </div>
              </div>
            )}
          </div>

        </div>
      )}

      {/* Missing Item Modal */}
      {isMissingModalOpen && (
        <div className="fixed inset-0 bg-black/50 z-50 flex items-center justify-center p-4">
          <div className="bg-white rounded-2xl w-full max-w-md overflow-hidden shadow-2xl flex flex-col">
            <div className="px-6 py-4 bg-teal-600 text-white flex justify-between items-center">
              <h2 className="text-xl font-bold">تسجيل صنف غير موجود (نواقص)</h2>
              <button 
                onClick={() => setIsMissingModalOpen(false)}
                className="p-1 hover:bg-teal-700 rounded-lg transition-colors"
              >
                <X className="w-5 h-5" />
              </button>
            </div>
            
            <div className="p-6">
              <form id="missingItemForm" onSubmit={submitMissingItem} className="space-y-4">
                <div>
                  <label className="block text-sm font-bold text-gray-700 mb-1">اسم الصنف المطلوب</label>
                  <input
                    required
                    type="text"
                    value={missingName}
                    onChange={e => setMissingName(e.target.value)}
                    className="w-full border-gray-300 rounded-lg shadow-sm focus:border-teal-500 focus:ring-teal-500"
                    placeholder="اكتب اسم الصنف بدقة..."
                  />
                </div>
                <div>
                  <label className="block text-sm font-bold text-gray-700 mb-1">الكمية المطلوبة (التي طلبها العميل)</label>
                  <input
                    required
                    type="number"
                    min="1"
                    value={missingQty}
                    onChange={e => setMissingQty(parseInt(e.target.value) || 1)}
                    className="w-full border-gray-300 rounded-lg shadow-sm focus:border-teal-500 focus:ring-teal-500"
                  />
                </div>
              </form>
            </div>
            
            <div className="px-6 py-4 bg-gray-50 border-t border-gray-100 flex justify-end gap-3">
              <button
                type="button"
                onClick={() => setIsMissingModalOpen(false)}
                className="px-6 py-2 border border-gray-300 rounded-lg text-gray-700 hover:bg-gray-100 font-semibold transition-colors"
                disabled={isSubmittingMissing}
              >
                إلغاء
              </button>
              <button
                type="submit"
                form="missingItemForm"
                disabled={isSubmittingMissing}
                className="px-6 py-2 bg-teal-600 text-white rounded-lg hover:bg-teal-700 font-bold shadow-sm transition-colors"
              >
                {isSubmittingMissing ? 'جاري التسجيل...' : 'تسجيل وإرسال للمخزن'}
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
