import axios from 'axios';
import { setupAuthInterceptor } from '../../auth/authInterceptor';

// Base API configuration
const API_BASE_URL = 'http://localhost:8080/api';

// Create axios instance without authentication
const apiClient = axios.create({
  baseURL: API_BASE_URL,
  headers: {
    'Content-Type': 'application/json',
  },
  timeout: 60000, // 60 seconds timeout (increased for PDF upload and AI processing)
});

setupAuthInterceptor(apiClient);

// Request interceptor for error handling
apiClient.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response) {
      // Server responded with error
      console.error('API Error:', error.response.data);
      return Promise.reject(error.response.data);
    } else if (error.request) {
      // Request made but no response
      console.error('Network Error:', error.request);
      return Promise.reject({ error: 'Network error. Please check if backend is running.' });
    } else {
      // Something else happened
      console.error('Error:', error.message);
      return Promise.reject({ error: error.message });
    }
  }
);

// ==================== SUPPLIER APIs ====================

export interface Supplier {
  supplierId: number;
  supplierName: string;
  supplierPhone?: string;
  supplierEmail: string;
  country: string;
  rating?: number;
  currency: string;
  activeStatus: 'ACTIVE' | 'INACTIVE';
}

export interface SupplierAnalyticsKpis {
  onTimeRate: number;
  fillRate: number;
  qualityRate: number;
  avgPrice: number;
  onTimeTrend: number;
  qualityTrend: number;
}

export interface SupplierAnalyticsPerformanceScores {
  delivery: number;
  fill: number;
  quality: number;
  price: number;
  deliveryTrend: number;
  qualityTrend: number;
}

export interface SupplierAnalyticsRadarPoint {
  metric: string;
  score: number;
}

export interface SupplierAnalyticsItem {
  rank: number;
  supplierId: string;
  name: string;
  ccScore: number;
  rating: number;
  trend: 'up' | 'down' | 'stable';
  totalOrders: number;
  totalValue: number;
  kpis: SupplierAnalyticsKpis;
  performanceScores: SupplierAnalyticsPerformanceScores;
  radarData: SupplierAnalyticsRadarPoint[];
}

export interface SupplierAnalyticsSummary {
  avgOnTimeRate: number;
  avgQualityRate: number;
  avgFillRate: number;
  avgRating: number;
  totalSuppliersAnalyzed: number;
  topSupplierName: string;
}

export interface SupplierAnalyticsResponse {
  status: string;
  dataSource: string;
  generatedAt: string;
  computedInSec: number;
  suppliers: SupplierAnalyticsItem[];
  summary: SupplierAnalyticsSummary;
}

export interface SupplierCreateRequest {
  supplierName: string;
  supplierPhone?: string;
  supplierEmail: string;
  country: string;
  rating?: number;
  currency: string;
}

export interface SupplierUpdateRequest {
  supplierName?: string;
  supplierPhone?: string;
  supplierEmail?: string;
  country?: string;
  rating?: number;
  currency?: string;
}

export const supplierAPI = {
  // Get all suppliers
  getAll: async (): Promise<Supplier[]> => {
    const response = await apiClient.get<Supplier[]>('/purchases/suppliers');
    return response.data;
  },

  // Get lightweight lookups for dropdowns
  getLookups: async (): Promise<{ id: number; name: string }[]> => {
    const response = await apiClient.get<{ id: number; name: string }[]>('/purchases/suppliers/lookup');
    return response.data;
  },

  // Get supplier by ID
  getById: async (id: string): Promise<Supplier> => {
    const response = await apiClient.get<Supplier>(`/purchases/suppliers/${id}`);
    return response.data;
  },

  // Create supplier
  create: async (data: SupplierCreateRequest): Promise<Supplier> => {
    const response = await apiClient.post<Supplier>('/purchases/suppliers', data);
    return response.data;
  },

  // Update supplier
  update: async (id: number, data: SupplierUpdateRequest): Promise<Supplier> => {
    const response = await apiClient.put<Supplier>(`/purchases/suppliers/${id}`, data);
    return response.data;
  },

  // Change supplier status
  changeStatus: async (id: number, active: boolean): Promise<void> => {
    await apiClient.patch(`/purchases/suppliers/${id}/status`, null, {
      params: { active }
    });
  },

  // Search suppliers
  search: async (name?: string, phone?: string): Promise<Supplier[]> => {
    const response = await apiClient.get<Supplier[]>('/purchases/suppliers/search', {
      params: { name, phone }
    });
    return response.data;
  },

  getAnalytics: async (): Promise<SupplierAnalyticsResponse> => {
    const response = await apiClient.get<SupplierAnalyticsResponse>('/purchases/suppliers/analytics');
    return response.data;
  },

  refreshAnalytics: async (): Promise<SupplierAnalyticsResponse> => {
    const response = await apiClient.post<SupplierAnalyticsResponse>('/purchases/suppliers/analytics/sync');
    return response.data;
  }
};

// ==================== RFQ APIs ====================

export interface RFQItem {
  rfqItemId?: number;
  rfqId?: number;
  productId: number;
  productName?: string;
  productSku?: string;
  productCategory?: string;
  qty: number;
  unitPrice?: number;
}

export interface RFQ {
  rfqId: number;
  userId: number;
  userName?: string;
  createdDate: string;
  status: 'DRAFT' | 'PENDING_APPROVAL' | 'QUOTED' | 'CONVERTED';
  statusArabic?: string;
  supplierId?: number;
  supplierName?: string;
  items: RFQItem[];
  itemsCount?: number;
  
  // Supplier response tracking
  responsesReceived?: number;
  suppliersInvited?: number;
  canConvertToPO?: boolean;
  conversionBlockReason?: string;
  
  // Best quotation info
  bestQuoteTotal?: number;
  bestQuoteSupplier?: string;
  bestQuoteLeadTimeDays?: number;
  
  // Supplier responses (quotations) for details view
  supplierResponses?: SupplierResponse[];
}

export interface SupplierResponseItem {
  quotationItemId?: number;
  productId?: number;
  productName?: string;
  productSku?: string;
  quantity: number;
  unitPrice: number;
  totalPrice: number;
  availability?: 'IN_STOCK' | 'BACKORDER' | 'OUT_OF_STOCK' | 'UNKNOWN';
}

export interface SupplierResponse {
  quotationId: number;
  rfqId: number;
  supplierId?: number;
  supplierName: string;
  status: 'NOT_UPLOADED' | 'UPLOADED' | 'EXTRACTED_SUCCESS' | 'EXTRACTED_FAILED';
  statusArabic?: string;
  rfqNumber?: string;
  quotationDate?: string;
  currency?: string;
  subtotal?: number;
  tax?: number;
  grandTotal?: number;
  deliveryLeadTimeDays?: number;
  pdfFileName?: string;
  pdfPath?: string;
  items?: SupplierResponseItem[];
  uploadedAt?: string;
  extractedAt?: string;
  extractionError?: string;
}

export interface CreateRFQRequest {
  userId: number;
  supplierIds?: number[];
}

export interface RFQItemCreateRequest {
  productId: number;
  qty: number;
  unitPrice?: number;
}

export interface RFQItemUpdateRequest {
  qty?: number;
  unitPrice?: number;
}

export interface POItem {
  lineId: number;
  poId: number;
  productId?: number;
  productName?: string;
  productSku?: string;
  quantity?: number;
  unitPrice?: number; // BigDecimal comes as number
  discount?: number;
  lineTotal?: number;
}

export interface PO {
  poId: number;
  rfqId?: number;
  poNumber?: string;
  orderDate?: string;
  expectedDate?: string;
  totalAmount?: number;
  status?: string;
  supplierId?: number;
  supplierName?: string;
  requestedBy?: number;
  requestedByName?: string;
  createdDate?: string; // Alias for orderDate for frontend compatibility
  // Line items with product details
  items?: POItem[];
  itemsCount?: number;
  // Totals calculated from items
  subtotal?: number;
  tax?: number;
  grandTotal?: number;
  currency?: string;
}

export interface RFQRecommendationRequest {
  topNSuppliersFromRanking?: number;
  objective?: 'cost' | 'balanced';
  costWeight?: number;
  performanceWeight?: number;
  minSuppliers?: number;
  maxSuppliers?: number;
  maxSuppliersPerProduct?: number;
  minOrderQty?: number;
}

export interface RFQRecommendationConstraints {
  minSuppliers?: number;
  maxSuppliers?: number;
  maxSuppliersPerProduct?: number;
  minOrderQty?: number;
}

export interface RFQRecommendationSummary {
  totalCost: number;
  avgPerformanceScore: number;
  usedSuppliersCount: number;
}

export interface RFQRecommendedSupplier {
  name: string;
  supplierId?: string;
  ccScore?: number;
  rating?: number;
}

export interface RFQRecommendationAllocation {
  productId: string;
  supplier: string;
  quantity: number;
  unitPrice: number;
  cost: number;
  performanceScore: number;
  predictedLeadTime?: number;
}

export interface RFQRecommendationResponse {
  status: string;
  generatedAt: string;
  objective: 'cost' | 'balanced';
  constraints?: RFQRecommendationConstraints;
  summary: RFQRecommendationSummary;
  recommendedSuppliers: RFQRecommendedSupplier[];
  allocations: RFQRecommendationAllocation[];
  /**
   * "ai"                 → produced by the Python pipeline (TOPSIS + PuLP).
   * "fallback-heuristic" → produced by the Java local min-price fallback
   *                        (AI service down or rejected the input).
   * May be absent on older responses.
   */
  aiMode?: 'ai' | 'fallback-heuristic';
}

export const rfqAPI = {
  // Get all RFQs
  getAll: async (): Promise<RFQ[]> => {
    const response = await apiClient.get<RFQ[]>('/purchases/rfqs');
    return response.data;
  },

  // Get RFQ by ID
  getById: async (id: string): Promise<RFQ> => {
    const response = await apiClient.get<RFQ>(`/purchases/rfqs/${id}`);
    return response.data;
  },

  // Create RFQ
  create: async (data: CreateRFQRequest): Promise<RFQ> => {
    const response = await apiClient.post<RFQ>('/purchases/rfqs', data);
    return response.data;
  },

  // Add item to RFQ
  addItem: async (rfqId: number, item: RFQItemCreateRequest): Promise<RFQItem> => {
    const response = await apiClient.post<RFQItem>(`/purchases/rfqs/${rfqId}/items`, item);
    return response.data;
  },

  // Update RFQ item
  updateItem: async (itemId: number, item: RFQItemUpdateRequest): Promise<RFQItem> => {
    const response = await apiClient.put<RFQItem>(`/purchases/rfqs/items/${itemId}`, item);
    return response.data;
  },

  // Delete RFQ item
  deleteItem: async (itemId: number): Promise<void> => {
    await apiClient.delete(`/purchases/rfqs/items/${itemId}`);
  },

  // Convert RFQ to PO
  convertToPO: async (rfqId: number): Promise<PO> => {
    const response = await apiClient.post<PO>(`/purchases/rfqs/${rfqId}/purchase-orders`);
    return response.data;
  },

  // Upload PDF and extract RFQ data
  uploadPDF: async (rfqId: number, file: File): Promise<ExtractedRFQ> => {
    const formData = new FormData();
    formData.append('file', file);
    const response = await apiClient.post<ExtractedRFQ>(`/rfq/${rfqId}/upload-pdf`, formData, {
      headers: {
        'Content-Type': 'multipart/form-data',
      },
    });
    return response.data;
  },

  // Confirm and save extracted RFQ data
  confirmExtraction: async (rfqId: number, data: ExtractedRFQ): Promise<any> => {
    const response = await apiClient.post(`/rfq/${rfqId}/confirm-extraction`, data);
    return response.data;
  },

  recommendSuppliers: async (
    rfqId: number,
    data: RFQRecommendationRequest = {}
  ): Promise<RFQRecommendationResponse> => {
    const response = await apiClient.post<RFQRecommendationResponse>(
      `/purchases/rfqs/${rfqId}/supplier-recommendations`,
      data
    );
    return response.data;
  }
};

// ==================== Extracted RFQ Interfaces ====================

export interface ExtractedRFQItem {
  productName: string;
  quantity: number;
  unitPrice: number;
  totalPrice: number;
}

export interface ExtractedRFQ {
  supplierName: string;
  rfqNumber?: string;
  quotationDate?: string;
  currency?: string;
  items: ExtractedRFQItem[];
  subtotal?: number;
  tax?: number;
  grandTotal: number;
  deliveryLeadTimeDays?: number;
  
  // Metadata fields (from backend)
  extractedAt?: string;
  pdfFileName?: string;
  pdfFileSize?: number;
  extractionStatus?: 'SUCCESS' | 'PARTIAL' | 'NEEDS_REVIEW';
  validationNotes?: string;
  rawExtractedText?: string;
  rawAIResponse?: string;
}

export interface APIError {
  error: string;
  status?: string;
}

// ==================== Demand Forecast APIs ====================

export interface ForecastProductItem {
  product_code: string;
  item_name: string;
}

export interface ForecastProductsResponse {
  total: number;
  products: ForecastProductItem[];
}

export interface ForecastWeek {
  week: number;
  forecast: number;
  lower_80: number;
  upper_80: number;
  lower_95: number;
  upper_95: number;
}

export interface ForecastRequest {
  product_code: string;
  weeks_ahead?: number;
  current_stock?: number;
  safety_stock_weeks?: number;
}

export interface ForecastResponse {
  product_code: string;
  item_name: string;
  weeks_forecast: ForecastWeek[];
  total_forecast: number;
  safety_stock: number;
  current_stock: number;
  recommended_order: number;
  history_weeks: number;
  avg_weekly_demand: number;
}

export interface ForecastHealthResponse {
  status: string;
  model: string;
  data_rows: number;
  products: number;
}

export const forecastAPI = {
  health: async (): Promise<ForecastHealthResponse> => {
    const response = await apiClient.get<ForecastHealthResponse>('/inventory/forecast/health');
    return response.data;
  },

  getProducts: async (): Promise<ForecastProductsResponse> => {
    const response = await apiClient.get<ForecastProductsResponse>('/inventory/forecast/products');
    return response.data;
  },

  forecast: async (payload: ForecastRequest): Promise<ForecastResponse> => {
    const response = await apiClient.post<ForecastResponse>('/inventory/forecast', payload);
    return response.data;
  },
};

// ==================== Purchase Order APIs ====================

export const purchaseOrderAPI = {
  // Get all purchase orders
  getAll: async (): Promise<PO[]> => {
    const response = await apiClient.get<PO[]>('/purchases/orders');
    return response.data;
  },

  // Get purchase order by ID
  getById: async (id: string): Promise<PO> => {
    const response = await apiClient.get<PO>(`/purchases/orders/${id}`);
    return response.data;
  },

  // Get returned POs
  getReturnedPOs: async (): Promise<PO[]> => {
    const response = await apiClient.get<PO[]>('/purchases/orders/returned');
    return response.data;
  },

  // Handle supplier return response
  handleSupplierReturnResponse: async (poId: number, outcome: 'ACCEPTED' | 'REPLACEMENT' | 'REJECTED'): Promise<PO> => {
    const response = await apiClient.post<PO>(`/purchases/orders/${poId}/supplier-return-response`, null, {
      params: { outcome }
    });
    return response.data;
  }
};

// ==================== Warehouse Request APIs ====================

export interface WarehouseRequest {
  id: number;
  branch: string;
  location: string;
  locationId?: number;
  requestedBy: string;
  requestDate: string;
  totalItems: number;
  totalValue: string;
  priority: string;
  status: 'pending' | 'approved' | 'rejected' | 'processing';
  rfqId?: number; // ID of the created RFQ when converted
  
  // Product details
  productId?: number;
  productName?: string;
  productSku?: string;
  requestedQty?: number;
  
  // Supplier details
  supplierId?: number;
  supplierName?: string;
}

export interface RejectRequest {
  reason?: string;
}

export const warehouseRequestAPI = {
  // Get all warehouse requests
  getAll: async (): Promise<WarehouseRequest[]> => {
    const response = await apiClient.get<WarehouseRequest[]>('/warehouse-requests');
    return response.data;
  },

  // Get warehouse request by ID
  getById: async (id: string): Promise<WarehouseRequest> => {
    const response = await apiClient.get<WarehouseRequest>(`/warehouse-requests/${id}`);
    return response.data;
  },

  // Approve warehouse request
  approve: async (id: string): Promise<WarehouseRequest> => {
    const response = await apiClient.post<WarehouseRequest>(`/warehouse-requests/${id}/approve`);
    return response.data;
  },

  // Reject warehouse request
  reject: async (id: number, data?: RejectRequest): Promise<WarehouseRequest> => {
    const response = await apiClient.post<WarehouseRequest>(`/warehouse-requests/${id}/reject`, data || {});
    return response.data;
  },

  // Convert warehouse request to RFQ
  convertToRFQ: async (id: string): Promise<WarehouseRequest> => {
    const response = await apiClient.post<WarehouseRequest>(`/warehouse-requests/${id}/convert-to-rfq`);
    return response.data;
  }
};

// ==================== Purchase Return APIs ====================

export interface PurchaseReturnItem {
  id?: number;
  productId: string;
  locationId: string;
  quantity: number;
}

export interface PurchaseReturn {
  id?: number;
  poId: number;
  grId?: number;
  supplierId: number;
  returnDate?: string;
  reason: string;
  status?: string;
  items: PurchaseReturnItem[];
}

export const purchaseReturnAPI = {
  getAll: async (): Promise<PurchaseReturn[]> => {
    const response = await apiClient.get<PurchaseReturn[]>('/purchases/returns');
    return response.data;
  },

  create: async (data: PurchaseReturn): Promise<PurchaseReturn> => {
    const response = await apiClient.post<PurchaseReturn>('/purchases/returns', data);
    return response.data;
  }
};

export default apiClient;

