import React, { useState, useRef, useEffect, useCallback } from 'react';
import { Search, Plus, Minus, Trash2, ShoppingCart, CreditCard, Loader2, LogOut } from 'lucide-react';
import apiClient from '../inventory/lib/api/client';
import { toast } from 'sonner';

type Product = {
  productId: number;
  name: string;
  barcode: string;
  sellingPrice: number;
  availableStock: number;
};

type CartItem = Product & {
  quantity: number;
};

// Reusable currency formatting utility function
export const formatEGP = (amount: number) => {
  return new Intl.NumberFormat('ar-EG', {
    style: 'currency',
    currency: 'EGP',
  }).format(amount);
};

export default function PosScreen() {
  const [cart, setCart] = useState<CartItem[]>([]);
  const [searchQuery, setSearchQuery] = useState('');
  const [isSearchFocused, setIsSearchFocused] = useState(false);
  const [searchResults, setSearchResults] = useState<Product[]>([]);
  
  const searchInputRef = useRef<HTMLInputElement>(null);
  const searchContainerRef = useRef<HTMLDivElement>(null);
  
  const [quickProducts, setQuickProducts] = useState<Product[]>([]);
  const [isCheckoutLoading, setIsCheckoutLoading] = useState(false);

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
    searchInputRef.current?.focus();
  }, []);

  const fetchProducts = useCallback(async (query: string = '') => {
    try {
      const response = await apiClient.get(`/inventory/pos-products/search?query=${encodeURIComponent(query)}`);
      // Spring Data Page object returns data in .content
      return response.data?.content || response.data || [];
    } catch (error) {
      console.error('Error fetching products:', error);
      // Only show error toast for explicit search submissions, not autocomplete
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
        toast.error('المنتج غير موجود أو نافذ من المخزون!');
        setSearchQuery('');
      }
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
          return prev;
        }
        return prev.map((item) =>
          item.productId === product.productId ? { ...item, quantity: item.quantity + 1 } : item
        );
      }
      
      if (product.availableStock <= 0) {
        toast.warning('هذا المنتج غير متوفر حالياً');
        return prev;
      }
      return [...prev, { ...product, quantity: 1 }];
    });
  };

  const updateQuantity = (id: number, delta: number) => {
    setCart((prev) =>
      prev
        .map((item) => {
          if (item.productId === id) {
            const newQty = item.quantity + delta;
            if (newQty > item.availableStock) {
              toast.warning(`الكمية المطلوبة تتجاوز المخزون المتوفر (${item.availableStock})`);
              return item;
            }
            return { ...item, quantity: newQty };
          }
          return item;
        })
        .filter((item) => item.quantity > 0)
    );
  };

  const removeFromCart = (id: number) => {
    setCart((prev) => prev.filter((item) => item.productId !== id));
  };

  const handleCheckout = async () => {
    if (cart.length === 0) return;
    setIsCheckoutLoading(true);

    try {
      const payload = {
        paymentMethod: "CASH",
        items: cart.map(item => ({
          productId: Number(item.productId),
          quantity: Number(item.quantity)
        }))
      };

      await apiClient.post('/pos/checkout', payload);
      
      toast.success('تمت عملية البيع بنجاح');
      setCart([]);
      
      // Refresh quick products stock after successful checkout
      fetchProducts('').then(products => setQuickProducts(products));
      
      // Focus back to search bar for next customer
      setTimeout(() => searchInputRef.current?.focus(), 100);
      
    } catch (error: any) {
      if (error.response?.data?.message) {
        toast.error(`خطأ: ${error.response.data.message}`, {
          duration: 5000, // Show longer for readability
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
      
      {/* Top Header Bar */}
      <header className="w-full bg-white border-b border-gray-200 px-6 py-4 flex justify-between items-center shadow-sm z-20">
        <div className="flex items-center gap-3 text-teal-700">
          <ShoppingCart className="w-7 h-7" />
          <h1 className="text-xl font-bold">
            نقطة البيع (POS) <span className="text-gray-400 font-normal hidden md:inline"> - نظام إدارة الصيدلية الذكي</span>
          </h1>
        </div>
        <button
          onClick={handleLogout}
          className="flex items-center gap-2 px-4 py-2 rounded-lg text-red-600 hover:bg-red-50 transition-colors font-semibold"
        >
          تسجيل الخروج
          <LogOut className="w-5 h-5" />
        </button>
      </header>

      {/* Main Split Layout */}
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
              <div className="absolute top-full left-0 right-0 mt-2 bg-white rounded-xl shadow-lg border border-gray-100 z-50 p-6 text-center text-gray-500">
                لا توجد نتائج مطابقة لـ "{searchQuery}"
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
    </div>
  );
}
