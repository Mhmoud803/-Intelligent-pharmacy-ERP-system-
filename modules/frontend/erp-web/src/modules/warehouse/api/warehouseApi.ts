import axios from 'axios';
import { setupAuthInterceptor } from '../../auth/authInterceptor';

const API_BASE_URL = 'http://localhost:8080/api';

const apiClient = axios.create({
  baseURL: API_BASE_URL,
  headers: { 'Content-Type': 'application/json' },
  timeout: 30000,
});

setupAuthInterceptor(apiClient);

apiClient.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response) {
      console.error('API Error:', error.response.data);
      return Promise.reject(error.response.data);
    } else if (error.request) {
      console.error('Network Error:', error.request);
      return Promise.reject({ message: 'خطأ في الشبكة. تأكد من تشغيل الخادم.' });
    }
    return Promise.reject({ message: error.message });
  }
);

// ==================== Types ====================

export interface ReceiptLineResponse {
  id: number;
  productId: number;
  productName: string;
  orderedQuantity: number | null;
  qtyReceived: number;
  batchNumber: string | null;
  expiryDate: string | null;
}

export interface InspectionResponse {
  id: number;
  receiptId: number;
  status: string;
  inspectedById: number | null;
  inspectedAt: string | null;
  notes: string | null;
}

export interface ReceiptResponse {
  id: number;
  poId: number | null;
  warehouseId: number;
  warehouseName: string;
  supplierId: number | null;
  supplierName: string | null;
  status: 'PENDING' | 'BLOCKED' | 'RELEASED' | 'REJECTED';
  receivedAt: string;
  createdAt: string;
  createdById: number | null;
  lines: ReceiptLineResponse[];
  inspections: InspectionResponse[];
}

export interface CreateReceiptRequest {
  poId: number;
  warehouseId: number;
  createdBy?: number;
}

export interface InspectReceiptRequest {
  decision: 'PASSED' | 'FAILED';
  inspectedBy?: number;
  notes?: string;
}

export interface WarehouseResponse {
  id: number;
  name: string;
  location: string | null;
  capacity: number | null;
  locationId: number | null;
}

export interface ReceiptFilters {
  status?: string;
  warehouseId?: number;
}

// ── Purchase Order types (from Purchases module) ────

export interface POItemDTO {
  lineId: number;
  poId: number;
  productId: number;
  productName: string;
  productSku: string | null;
  quantity: number;
  unitPrice: number;
  discount: number;
  lineTotal: number;
}

export interface PurchaseOrderDTO {
  poId: number;
  poNumber: string;
  orderDate: string | null;
  expectedDate: string | null;
  totalAmount: number | null;
  status: string;
  supplierId: number | null;
  supplierName: string;
  requestedBy: number | null;
  requestedByName: string | null;
  items: POItemDTO[];
  itemsCount: number;
  grandTotal: number | null;
  currency: string | null;
}

// ── Transfer types ──────────────────────────────────────

export interface TransferItemResponse {
  id: number;
  productId: number;
  productName: string;
  batchNumber: string | null;
  quantity: number;
}

export interface TransferResponse {
  id: number;
  sourceWarehouseId: number;
  sourceWarehouseName: string;
  destinationWarehouseId: number;
  destinationWarehouseName: string;
  transferDate: string;
  totalQuantity: number;
  status: 'PENDING' | 'IN_TRANSIT' | 'COMPLETED' | 'CANCELLED';
  items: TransferItemResponse[];
}

export interface TransferItemInput {
  productId: number;
  batchNumber?: string;
  quantity: number;
}

export interface CreateTransferRequest {
  sourceWarehouseId: number;
  destinationWarehouseId: number;
  items: TransferItemInput[];
}

export interface TransferFilters {
  status?: string;
  sourceWarehouseId?: number;
  destinationWarehouseId?: number;
}

// ==================== Dashboard API ====================

export interface DashboardData {
  receipts: { total: number; blocked: number; released: number; rejected: number };
  transfers: { inTransit: number; completed: number };
  stockRequests: { pending: number; fulfilled: number; redirected: number; escalated: number };
  lowStockCount: number;
}

export const dashboardApi = {
  get: async (): Promise<DashboardData> => {
    const { data } = await apiClient.get<DashboardData>('/warehouse/dashboard');
    return data;
  },
};

// ==================== Receipt APIs ====================

export const receiptsApi = {
  getReceipts: async (filters?: ReceiptFilters): Promise<ReceiptResponse[]> => {
    const params: Record<string, string | number> = {};
    if (filters?.status) params.status = filters.status;
    if (filters?.warehouseId) params.warehouseId = filters.warehouseId;
    const { data } = await apiClient.get<ReceiptResponse[]>('/warehouse/receipts', { params });
    return data;
  },

  getReceiptById: async (id: number): Promise<ReceiptResponse> => {
    const { data } = await apiClient.get<ReceiptResponse>(`/warehouse/receipts/${id}`);
    return data;
  },

  createReceipt: async (request: CreateReceiptRequest): Promise<ReceiptResponse> => {
    const { data } = await apiClient.post<ReceiptResponse>('/warehouse/receipts', request);
    return data;
  },

  confirmReceipt: async (receiptId: number): Promise<ReceiptResponse> => {
    const { data } = await apiClient.post<ReceiptResponse>(`/warehouse/receipts/${receiptId}/confirm`);
    return data;
  },

  inspectReceipt: async (receiptId: number, request: InspectReceiptRequest): Promise<InspectionResponse> => {
    const { data } = await apiClient.post<InspectionResponse>(`/warehouse/receipts/${receiptId}/inspect`, request);
    return data;
  },
};

// ==================== Transfer APIs ====================

export const transfersApi = {
  getTransfers: async (filters?: TransferFilters): Promise<TransferResponse[]> => {
    const params: Record<string, string | number> = {};
    if (filters?.status) params.status = filters.status;
    if (filters?.sourceWarehouseId) params.sourceWarehouseId = filters.sourceWarehouseId;
    if (filters?.destinationWarehouseId) params.destinationWarehouseId = filters.destinationWarehouseId;
    const { data } = await apiClient.get<TransferResponse[]>('/warehouse/transfers', { params });
    return data;
  },

  getTransferById: async (id: number): Promise<TransferResponse> => {
    const { data } = await apiClient.get<TransferResponse>(`/warehouse/transfers/${id}`);
    return data;
  },

  createTransfer: async (request: CreateTransferRequest): Promise<TransferResponse> => {
    const { data } = await apiClient.post<TransferResponse>('/warehouse/transfers', request);
    return data;
  },

  dispatchTransfer: async (id: number): Promise<TransferResponse> => {
    const { data } = await apiClient.post<TransferResponse>(`/warehouse/transfers/${id}/dispatch`);
    return data;
  },

  receiveTransfer: async (id: number): Promise<TransferResponse> => {
    const { data } = await apiClient.post<TransferResponse>(`/warehouse/transfers/${id}/receive`);
    return data;
  },
};

// ==================== Warehouse APIs ====================

export const warehousesApi = {
  getAll: async (): Promise<WarehouseResponse[]> => {
    const { data } = await apiClient.get<WarehouseResponse[]>('/warehouse');
    return data;
  },
};

// ==================== Purchase Order APIs ====================

export const purchaseOrdersApi = {
  getReceivable: async (): Promise<PurchaseOrderDTO[]> => {
    const { data } = await apiClient.get<PurchaseOrderDTO[]>('/purchases/orders/receivable');
    return data;
  },

  getById: async (id: number): Promise<PurchaseOrderDTO> => {
    const { data } = await apiClient.get<PurchaseOrderDTO>(`/purchases/orders/${id}`);
    return data;
  },
};

// ==================== Product APIs ====================

export interface ProductDTO {
  id: number;
  name: string;
  barcode: string | null;
  sku: string | null;
  cost: number | null;
  sellingPrice: number | null;
}

export const productsApi = {
  search: async (filter?: string): Promise<{ content: ProductDTO[] }> => {
    const params: Record<string, string | number> = { size: 200 };
    if (filter) params.filter = filter;
    const { data } = await apiClient.get<{ content: ProductDTO[] }>('/inventory/products', { params });
    return data;
  },
};

// ==================== Node / Orchestration APIs ====================

export interface NodeResponse {
  id: number;
  name: string;
  warehouseId: number;
  warehouseName: string;
  location: string | null;
  active: boolean;
  createdAt: string;
}

export interface NodeStockResponse {
  id: number;
  productId: number;
  productName: string;
  availableQuantity: number;
  reorderThreshold: number;
  stockStatus: 'LOW' | 'NORMAL';
}

export interface StockRequestResponse {
  id: number;
  nodeId: number;
  nodeName: string;
  productId: number;
  productName: string;
  requestedQuantity: number;
  status: 'PENDING' | 'FULFILLED' | 'REDIRECTED' | 'ESCALATED';
  sourceDescription: string | null;
  createdAt: string;
  resolvedAt: string | null;
}

export interface CreateNodeRequest {
  name: string;
  warehouseId: number;
  location?: string;
}

export const nodesApi = {
  getAll: async (): Promise<NodeResponse[]> => {
    const { data } = await apiClient.get<NodeResponse[]>('/warehouse/nodes');
    return data;
  },

  getById: async (id: number): Promise<NodeResponse> => {
    const { data } = await apiClient.get<NodeResponse>(`/warehouse/nodes/${id}`);
    return data;
  },

  create: async (request: CreateNodeRequest): Promise<NodeResponse> => {
    const { data } = await apiClient.post<NodeResponse>('/warehouse/nodes', request);
    return data;
  },

  getStock: async (nodeId: number): Promise<NodeStockResponse[]> => {
    const { data } = await apiClient.get<NodeStockResponse[]>(`/warehouse/nodes/${nodeId}/stock`);
    return data;
  },

  checkLowStock: async (nodeId: number, productId: number): Promise<StockRequestResponse | null> => {
    const { data } = await apiClient.post<StockRequestResponse | null>(
      `/warehouse/nodes/${nodeId}/low-stock-checks/${productId}`
    );
    return data;
  },

  getRequests: async (): Promise<StockRequestResponse[]> => {
    const { data } = await apiClient.get<StockRequestResponse[]>('/warehouse/nodes/requests');
    return data;
  },
};

export default apiClient;
