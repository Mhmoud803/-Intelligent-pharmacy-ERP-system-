import axios from 'axios';
import { setupAuthInterceptor } from '../../auth/authInterceptor';

const API_BASE_URL = 'http://localhost:8080/api';

const apiClient = axios.create({
  baseURL: API_BASE_URL,
  headers: { 'Content-Type': 'application/json' },
  timeout: 30000,
});

setupAuthInterceptor(apiClient);

// ── Types ──────────────────────────────────────────────────────────

export type RoleType =
  | 'ROLE_WAREHOUSE_CLERK'
  | 'ROLE_INVENTORY_MANAGER'
  | 'ROLE_PURCHASES_OFFICER'
  | 'ROLE_PHARMACIST'
  | 'ROLE_GENERAL_MANAGER'
  | 'ROLE_FINANCIAL_MANAGER'
  | 'ROLE_ADMIN';

export interface CreateEmployeeRequest {
  fullName: string;
  email: string;
  plainTextPassword: string;
  role: RoleType;
  locationId?: string; // UUID string
}

export interface EmployeeResponse {
  id: string;
  fullName: string;
  email: string;
  role: RoleType;
  locationName: string;
}

// ── API ────────────────────────────────────────────────────────────

export const employeeApi = {
  create: async (request: CreateEmployeeRequest): Promise<EmployeeResponse> => {
    const { data } = await apiClient.post<EmployeeResponse>('/admin/employees', request);
    return data;
  },
};

export default apiClient;
