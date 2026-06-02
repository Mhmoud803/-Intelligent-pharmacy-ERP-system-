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
  productId: string;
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
  locationId: string | null;
  isMainWarehouse?: boolean;
}

export interface WarehouseBatchDto {
  id: string;
  productId: string;
  productName: string;
  batchNumber: string | null;
  quantity: number;
  expiryDate: string | null;
}

export interface WarehouseProductSumDto {
  productId: string;
  productName: string;
  sku: string | null;
  totalValidQuantity: number;
}

export interface CreateReplenishmentPayload {
  productId: string;
  requestedQty: number;
  locationId?: string;
  targetLocationId?: string;
  notes?: string;
}

export interface ReceiptFilters {
  status?: string;
  warehouseId?: number;
}

// ── Purchase Order types (from Purchases module) ────

export interface POItemDTO {
  lineId: number;
  poId: number;
  productId: string;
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
  requestedBy: string | null;
  requestedByName: string | null;
  items: POItemDTO[];
  itemsCount: number;
  grandTotal: number | null;
  currency: string | null;
}

// ── Transfer types ──────────────────────────────────────

export interface StockTransfer {
  id: number;
  productId: string;
  productName?: string;
  sourceWarehouseId: number;
  destinationInventoryId: string;
  destinationLocationName?: string;
  transferredQty: number;
  status: 'IN_TRANSIT' | 'RECEIVED' | 'DENIED';
  transferDate: string;
}

export interface TransferItemResponse {
  id: number;
  productId: string;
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
  productId: string;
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
  locationId?: string;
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
    if (filters?.locationId) params.locationId = filters.locationId;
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

// ==================== Sub-Warehouse Management APIs ====================

export interface CreateSubWarehousePayload {
  name: string;
  address?: string;
  capacity?: number;
}

export interface SubWarehouseResponse {
  warehouseId: number;
  locationId: string;
  name: string;
  address: string | null;
  capacity: number | null;
  isMainWarehouse: boolean;
  stockLevelsSeedCount: number;
}

export const warehouseManagementApi = {
  createSubWarehouse: async (payload: CreateSubWarehousePayload): Promise<SubWarehouseResponse> => {
    const { data } = await apiClient.post<SubWarehouseResponse>('/warehouse/sub-warehouses', payload);
    return data;
  },
  getAll: async (): Promise<WarehouseResponse[]> => {
    const { data } = await apiClient.get<WarehouseResponse[]>('/warehouse/sub-warehouses');
    return data;
  },
};


export const warehouseStockApi = {
  getCurrentWarehouse: async (): Promise<WarehouseResponse> => {
    const { data } = await apiClient.get<WarehouseResponse>('/warehouse/me');
    return data;
  },

  getBatches: async (locationId: string): Promise<WarehouseBatchDto[]> => {
    const { data } = await apiClient.get<WarehouseBatchDto[]>('/warehouse/batches', {
      params: { locationId },
    });
    return data;
  },

  getProductSums: async (locationId: string): Promise<WarehouseProductSumDto[]> => {
    const { data } = await apiClient.get<WarehouseProductSumDto[]>('/warehouse/stock/summary', {
      params: { locationId },
    });
    return data;
  },

  createReplenishmentRequest: async (payload: CreateReplenishmentPayload): Promise<void> => {
    await apiClient.post('/inventory/replenishment-requests', payload);
  },
};

export const purchaseOrdersApi = {
  getReceivable: async (): Promise<PurchaseOrderDTO[]> => {
    const { data } = await apiClient.get<PurchaseOrderDTO[]>('/purchases/orders/receivable');
    return data;
  },

  getById: async (id: string): Promise<PurchaseOrderDTO> => {
    const { data } = await apiClient.get<PurchaseOrderDTO>(`/purchases/orders/${id}`);
    return data;
  },
};

export interface BatchReceiptRequest {
  locationId: string;
  expiryDate: string; // YYYY-MM-DD
  productionDate?: string; // YYYY-MM-DD
  batchNumber?: string;
}

export const externalPOReceivingApi = {
  getPOsReadyForReceiving: async (): Promise<PurchaseOrderDTO[]> => {
    const response = await apiClient.get<PurchaseOrderDTO[]>('/warehouse/receiving/pos');
    return response.data;
  },

  acceptPO: async (poId: number, payload: BatchReceiptRequest): Promise<void> => {
    await apiClient.post(`/warehouse/receiving/pos/${poId}/accept`, payload);
  },

  declinePO: async (poId: number): Promise<void> => {
    await apiClient.post(`/warehouse/receiving/pos/${poId}/decline`);
  },

  markAsDamaged: async (poId: number, payload: BatchReceiptRequest): Promise<void> => {
    await apiClient.post(`/warehouse/receiving/pos/${poId}/mark-damaged`, payload);
  }
};

export interface WarehousePurchaseOrderDTO {
  id: number;
  warehouseId: number;
  productId: string;
  productName: string;
  requestedQty: number;
  status: string;
  requestedDate: string;
  createdAt: string;
  rejectionReason?: string;
  receivedDate?: string;
}

export const warehousePurchasesApi = {
  getIncoming: async (): Promise<WarehousePurchaseOrderDTO[]> => {
    const { data } = await apiClient.get<WarehousePurchaseOrderDTO[]>('/warehouse/purchases/incoming');
    return data;
  },
  receive: async (poId: number): Promise<void> => {
    await apiClient.post(`/warehouse/purchases/${poId}/receive`);
  },
  reject: async (poId: number, reason: string): Promise<void> => {
    await apiClient.post(`/warehouse/purchases/${poId}/reject`, { reason });
  },
};

// ==================== Product APIs ====================

export interface ProductDTO {
  id: string;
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
  productId: string;
  productName: string;
  availableQuantity: number;
  reorderThreshold: number;
  stockStatus: 'LOW' | 'NORMAL';
}

export interface InventoryWarehouseRequest {
  id: number;
  productId: string;
  productName: string;
  requestedQty: number;
  currentWarehouseStock: number;
  status: string;
  supplierId?: number;
  nodeName?: string;
  locationName?: string;
  createdAt?: string;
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

  forwardRequest: async (requestId: number): Promise<void> => {
    await apiClient.post(`/warehouse/fulfillment/requests/${requestId}/forward`);
  },

  escalateToPurchases: async (requestId: number): Promise<void> => {
    await apiClient.post(`/warehouse/fulfillment/requests/${requestId}/escalate-to-purchases`);
  },

  fetchIncomingRequests: async (locationId: string): Promise<InventoryWarehouseRequest[]> => {
    const { data } = await apiClient.get<InventoryWarehouseRequest[]>('/warehouse/fulfillment/requests', { params: { locationId } });
    return data;
  },

  fulfillRequest: async (requestId: number): Promise<void> => {
    await apiClient.post(`/warehouse/fulfillment/requests/${requestId}/fulfill`);
  },

  requestPurchase: async (productId: string, requestedQty: number): Promise<void> => {
    await apiClient.post('/warehouse/fulfillment/requests/purchase', { productId, requestedQty });
  },
  fetchDispatchedTransfers: async (locationId: string): Promise<StockTransfer[]> => {
    const { data } = await apiClient.get<StockTransfer[]>('/warehouse/fulfillment/requests/transfers/dispatched', { params: { locationId } });
    return data;
  },
  fetchIncomingTransfers: async (locationId: string): Promise<StockTransfer[]> => {
    const { data } = await apiClient.get<StockTransfer[]>('/warehouse/fulfillment/requests/transfers/incoming', { params: { locationId } });
    return data;
  },
  receiveWarehouseTransfer: async (transferId: number): Promise<void> => {
    await apiClient.post(`/warehouse/fulfillment/requests/transfers/${transferId}/receive`);
  },
};

// ==================== Warehouse Branches APIs ====================

export interface WarehouseBranchDto {
  branchId: string;
  branchName: string;
  posId: string;
  createdAt: string;
}

export const warehouseBranchesApi = {
  getBranches: async (activeWarehouseId: string): Promise<WarehouseBranchDto[]> => {
    const { data } = await apiClient.get<WarehouseBranchDto[]>('/warehouse/branches', {
      headers: { 'X-Active-Warehouse-Id': activeWarehouseId }
    });
    return data;
  },
  createBranch: async (activeWarehouseId: string, name: string): Promise<WarehouseBranchDto> => {
    const { data } = await apiClient.post<WarehouseBranchDto>('/warehouse/branches', 
      { name, parentWarehouseId: activeWarehouseId }, 
      { headers: { 'X-Active-Warehouse-Id': activeWarehouseId } }
    );
    return data;
  }
};

// ==================== Warehouse Return APIs ====================

export interface WarehouseReturnItem {
  id?: number;
  productId: string;
  locationId: string;
  quantity: number;
}

export interface WarehouseReturn {
  id?: number;
  transferId: number;
  returnDate?: string;
  status?: 'UNDER_INSPECTION' | 'QUARANTINE' | 'RETURNED_TO_STOCK';
  items: WarehouseReturnItem[];
}

export interface UpdateReturnStatusRequest {
  status: 'UNDER_INSPECTION' | 'QUARANTINE' | 'RETURNED_TO_STOCK';
}

export const warehouseReturnAPI = {
  getAll: async (): Promise<WarehouseReturn[]> => {
    const { data } = await apiClient.get<WarehouseReturn[]>('/warehouse/returns');
    return data;
  },

  create: async (request: WarehouseReturn): Promise<WarehouseReturn> => {
    const { data } = await apiClient.post<WarehouseReturn>('/warehouse/returns', request);
    return data;
  },

  updateStatus: async (id: number, statusReq: UpdateReturnStatusRequest): Promise<WarehouseReturn> => {
    const { data } = await apiClient.patch<WarehouseReturn>(`/warehouse/returns/${id}/status`, statusReq);
    return data;
  }
};

// ==================== Product Requests APIs ====================

export interface ProductAdditionRequestDTO {
  id: number;
  missingLogId?: number;
  requestedName: string;
  description?: string;
  requestingLocationId: string;
  requestingLocationName?: string;
  currentAssignedLocationId: string;
  resolvedProductId?: string;
  status: 'PENDING' | 'FORWARDED' | 'APPROVED' | 'REJECTED';
  createdAt: string;
}

export interface WarehouseProductMasterDTO {
  id: string;
  name: string;
  sku: string | null;
  barcode: string | null;
  cost: number | null;
  sellingPrice: number | null;
  primaryCategory: string | null;
  activeBatchesCount: number;
}

export interface EvaluateProductPayload {
  name: string;
  barcode?: string;
  sku?: string;
  scientificName?: string;
  description?: string;
  cost?: number;
  sellingPrice?: number;
  isDrug?: boolean;
  controlledSubstance?: boolean;
  primaryCategoryId?: number;
}

export const warehouseProductsApi = {
  getMasterProducts: async (locationId: string): Promise<WarehouseProductMasterDTO[]> => {
    const { data } = await apiClient.get<WarehouseProductMasterDTO[]>('/warehouse/products/master', {
      params: { locationId },
    });
    return data;
  },

  evaluateRequest: async (
    locationId: string,
    requestId: number,
    product: EvaluateProductPayload
  ): Promise<ProductAdditionRequestDTO> => {
    const { data } = await apiClient.post<ProductAdditionRequestDTO>(
      '/warehouse/requests/evaluate',
      { requestId, product },
      { params: { locationId } }
    );
    return data;
  },
};

export const productRequestsApi = {
  getAssignedRequests: async (locationId: string): Promise<ProductAdditionRequestDTO[]> => {
    const { data } = await apiClient.get<ProductAdditionRequestDTO[]>(`/product-requests/assigned/${locationId}`);
    return data;
  },

  forwardRequest: async (id: number, locationId: string): Promise<ProductAdditionRequestDTO> => {
    const { data } = await apiClient.put<ProductAdditionRequestDTO>(`/product-requests/${id}/forward?locationId=${locationId}`);
    return data;
  },

  approveRequest: async (id: number, locationId: string, productId: string): Promise<ProductAdditionRequestDTO> => {
    const { data } = await apiClient.post<ProductAdditionRequestDTO>(`/product-requests/${id}/approve?locationId=${locationId}&productId=${productId}`);
    return data;
  },
};

export default apiClient;
