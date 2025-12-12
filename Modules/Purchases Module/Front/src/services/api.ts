import axios from 'axios';

// Base API configuration
const API_BASE_URL = 'http://localhost:8080/api';

// Create axios instance with authentication
const apiClient = axios.create({
  baseURL: API_BASE_URL,
  headers: {
    'Content-Type': 'application/json',
  },
  // HTTP Basic Authentication
  auth: {
    username: 'supplier_manager',
    password: 'password'
  }
});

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
  id: number;
  supplierName: string;
  supplierPhone?: string;
  supplierEmail: string;
  country: string;
  rating?: number;
  currency: string;
  activeStatus: 'ACTIVE' | 'INACTIVE';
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
    const response = await apiClient.get<Supplier[]>('/suppliers');
    return response.data;
  },

  // Get supplier by ID
  getById: async (id: number): Promise<Supplier> => {
    const response = await apiClient.get<Supplier>(`/suppliers/${id}`);
    return response.data;
  },

  // Create supplier
  create: async (data: SupplierCreateRequest): Promise<Supplier> => {
    const response = await apiClient.post<Supplier>('/suppliers', data);
    return response.data;
  },

  // Update supplier
  update: async (id: number, data: SupplierUpdateRequest): Promise<Supplier> => {
    const response = await apiClient.put<Supplier>(`/suppliers/${id}`, data);
    return response.data;
  },

  // Change supplier status
  changeStatus: async (id: number, active: boolean): Promise<void> => {
    await apiClient.patch(`/suppliers/${id}/status`, null, {
      params: { active }
    });
  },

  // Search suppliers
  search: async (name?: string, phone?: string): Promise<Supplier[]> => {
    const response = await apiClient.get<Supplier[]>('/suppliers/search', {
      params: { name, phone }
    });
    return response.data;
  }
};

// ==================== RFQ APIs ====================

export interface RFQItem {
  rfqItemId?: number;
  rfqId?: number;
  productId: number;
  qty: number;
  unitPrice?: number;
}

export interface RFQ {
  rfqId: number;
  userId: number;
  createdDate: string;
  status: 'DRAFT' | 'PENDING_APPROVAL' | 'CONVERTED';
  supplierId?: number;
  supplierName?: string;
  items: RFQItem[];
}

export interface CreateRFQRequest {
  userId: number;
  supplierId?: number;
  items: RFQItemCreateRequest[];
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

export interface PO {
  poId: number;
  rfqId: number;
  createdDate: string;
  supplierName?: string;
  totalAmount: number;
  status: string;
  expectedDate: string;
  warehouse: string;
  paymentTerms: string;
  notes: string;
}

export interface SupplierQuotationResponse {
  quotationId: number;
  rfqId: number;
  supplierId: number;
  supplierName: string;
  delayTime: number;
  totalAmount: number;
}

export const rfqAPI = {
  // Get all RFQs
  getAll: async (): Promise<RFQ[]> => {
    const response = await apiClient.get<RFQ[]>('/rfq');
    return response.data;
  },

  // Get RFQ by ID
  getById: async (id: number): Promise<RFQ> => {
    const response = await apiClient.get<RFQ>(`/rfq/${id}`);
    return response.data;
  },

  // Create RFQ
  create: async (data: CreateRFQRequest): Promise<RFQ> => {
    const response = await apiClient.post<RFQ>('/rfq', data);
    return response.data;
  },

  // Add item to RFQ
  addItem: async (rfqId: number, item: RFQItemCreateRequest): Promise<RFQItem> => {
    const response = await apiClient.post<RFQItem>(`/rfq/${rfqId}/items`, item);
    return response.data;
  },

  // Update RFQ item
  updateItem: async (itemId: number, item: RFQItemUpdateRequest): Promise<RFQItem> => {
    const response = await apiClient.put<RFQItem>(`/rfq/items/${itemId}`, item);
    return response.data;
  },

  // Delete RFQ item
  deleteItem: async (itemId: number): Promise<void> => {
    await apiClient.delete(`/rfq/items/${itemId}`);
  },

  // Convert RFQ to PO
  convertToPO: async (rfqId: number): Promise<PO> => {
    const response = await apiClient.post<PO>(`/rfq/${rfqId}/convert-to-po`);
    return response.data;
  },

  // Get supplier quotations/responses for an RFQ
  getResponses: async (rfqId: number): Promise<SupplierQuotationResponse[]> => {
    const response = await apiClient.get<SupplierQuotationResponse[]>(`/rfq/${rfqId}/responses`);
    return response.data;
  }
};

// ==================== Purchase Order APIs ====================

export interface POItemCreateRequest {
  productId: number;
  qty: number;
  unitPrice?: number;
}

export interface CreatePurchaseOrderRequest {
  supplierId?: number;
  expectedDate?: string;
  items: POItemCreateRequest[];
}

export const purchaseOrderAPI = {
  // Get all purchase orders
  getAll: async (): Promise<PO[]> => {
    const response = await apiClient.get<PO[]>('/purchase-orders');
    return response.data;
  },

  // Get purchase order by ID
  getById: async (id: number): Promise<PO> => {
    const response = await apiClient.get<PO>(`/purchase-orders/${id}`);
    return response.data;
  },

  // Create purchase order
  create: async (data: CreatePurchaseOrderRequest): Promise<PO> => {
    const response = await apiClient.post<PO>('/purchase-orders', data);
    return response.data;
  }
};

// ==================== Warehouse Request APIs ====================

export interface RequestItem {
  productId: number;
  productName: string;
  quantity: number;
  unitPrice: string;
  totalPrice: string;
}

export interface WarehouseRequest {
  id: number;
  branch: string;
  location: string;
  requestedBy: string;
  requestDate: string;
  totalItems: number;
  totalValue: string;
  priority: string;
  status: 'pending' | 'approved' | 'rejected' | 'processing';
  productId?: number;
  productName?: string;
  quantity?: number;
  supplierId?: number;
  supplierName?: string;
  items?: RequestItem[];
}

export interface RejectRequest {
  reason?: string;
}

export interface CreateWarehouseRequest {
  locationId: number;
  productId: number;
  supplierId?: number;
  requestedQty: number;
}

export const warehouseRequestAPI = {
  // Get all warehouse requests
  getAll: async (): Promise<WarehouseRequest[]> => {
    const response = await apiClient.get<WarehouseRequest[]>('/warehouse-requests');
    return response.data;
  },

  // Get warehouse request by ID
  getById: async (id: number): Promise<WarehouseRequest> => {
    const response = await apiClient.get<WarehouseRequest>(`/warehouse-requests/${id}`);
    return response.data;
  },

  // Create warehouse request
  create: async (data: CreateWarehouseRequest): Promise<WarehouseRequest> => {
    const response = await apiClient.post<WarehouseRequest>('/warehouse-requests', data);
    return response.data;
  },

  // Approve warehouse request
  approve: async (id: number): Promise<WarehouseRequest> => {
    const response = await apiClient.post<WarehouseRequest>(`/warehouse-requests/${id}/approve`);
    return response.data;
  },

  // Reject warehouse request
  reject: async (id: number, data?: RejectRequest): Promise<WarehouseRequest> => {
    const response = await apiClient.post<WarehouseRequest>(`/warehouse-requests/${id}/reject`, data || {});
    return response.data;
  }
};

export default apiClient;

