import apiClient from './client';
import type {
  MeasurementUnit,
  UpsertMeasurementUnitRequest,
} from './types';

export const measurementUnitsApi = {
  // Get all measurement units
  getAll: async (): Promise<MeasurementUnit[]> => {
    const { data } = await apiClient.get<MeasurementUnit[]>('/inventory/measurement-units');
    return data;
  },

  // Get single measurement unit by ID
  getById: async (unitId: string): Promise<MeasurementUnit> => {
    const { data } = await apiClient.get<MeasurementUnit>(`/inventory/measurement-units/${unitId}`);
    return data;
  },

  // Create new measurement unit
  create: async (unit: UpsertMeasurementUnitRequest): Promise<MeasurementUnit> => {
    const { data } = await apiClient.post<MeasurementUnit>('/inventory/measurement-units', unit);
    return data;
  },

  // Update existing measurement unit
  update: async (unitId: string, unit: UpsertMeasurementUnitRequest): Promise<MeasurementUnit> => {
    const { data } = await apiClient.patch<MeasurementUnit>(`/inventory/measurement-units/${unitId}`, unit);
    return data;
  },

  // Delete measurement unit
  delete: async (unitId: string): Promise<void> => {
    await apiClient.delete(`/inventory/measurement-units/${unitId}`);
  },
};
