import apiClient from './client';
import type {
  Batch,
  UpsertBatchRequest,
  PaginatedResponse,
  BatchFilters,
  BatchShelfAllocation,
  UpsertBatchShelfAllocationRequest,
} from './types';

export const batchesApi = {
  // Get active batches by location
  getActiveBatchesByLocation: async (locationId: string): Promise<Batch[]> => {
    const { data } = await apiClient.get<Batch[]>(`/inventory/active-batches?locationId=${locationId}`);
    return data;
  },

  // Get paginated and filtered batches
  getAll: async (filters?: BatchFilters): Promise<PaginatedResponse<Batch>> => {
    const { data } = await apiClient.get<PaginatedResponse<Batch>>('/inventory/batches', {
      params: filters,
    });
    return data;
  },

  // Get single batch by ID
  getById: async (batchId: string): Promise<Batch> => {
    const { data } = await apiClient.get<Batch>(`/inventory/batches/${batchId}`);
    return data;
  },

  // Create new batch
  create: async (batch: UpsertBatchRequest): Promise<Batch> => {
    const { data } = await apiClient.post<Batch>('/inventory/batches', batch);
    return data;
  },

  // Update existing batch
  update: async (batchId: string, batch: UpsertBatchRequest): Promise<Batch> => {
    const { data } = await apiClient.patch<Batch>(`/inventory/batches/${batchId}`, batch);
    return data;
  },

  // Delete batch
  delete: async (batchId: string): Promise<void> => {
    await apiClient.delete(`/inventory/batches/${batchId}`);
  },

  // Get shelf allocations for a batch
  getAllocations: async (batchId: string): Promise<BatchShelfAllocation[]> => {
    const { data } = await apiClient.get<BatchShelfAllocation[]>(`/inventory/batches/${batchId}/shelves`);
    return data;
  },

  // Create shelf allocation for batch
  createAllocation: async (
    batchId: string,
    allocation: UpsertBatchShelfAllocationRequest
  ): Promise<BatchShelfAllocation> => {
    const { data } = await apiClient.post<BatchShelfAllocation>(
      `/inventory/batches/${batchId}/shelves`,
      allocation
    );
    return data;
  },

  // Get single allocation
  getAllocationById: async (batchId: string, allocationId: string): Promise<BatchShelfAllocation> => {
    const { data } = await apiClient.get<BatchShelfAllocation>(
      `/inventory/batches/${batchId}/shelves/${allocationId}`
    );
    return data;
  },

  // Update allocation
  updateAllocation: async (
    batchId: string,
    allocationId: string,
    allocation: UpsertBatchShelfAllocationRequest
  ): Promise<BatchShelfAllocation> => {
    const { data } = await apiClient.patch<BatchShelfAllocation>(
      `/inventory/batches/${batchId}/shelves/${allocationId}`,
      allocation
    );
    return data;
  },

  // Delete allocation
  deleteAllocation: async (batchId: string, allocationId: string): Promise<void> => {
    await apiClient.delete(`/inventory/batches/${batchId}/shelves/${allocationId}`);
  },
};
