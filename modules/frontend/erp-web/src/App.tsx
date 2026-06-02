import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom';
import { QueryClientProvider } from '@tanstack/react-query';
import { Toaster } from 'sonner';

import { AuthProvider } from './modules/auth/AuthContext';
import LoginPage from './modules/auth/pages/LoginPage';
import UnauthorizedPage from './modules/auth/pages/UnauthorizedPage';
import ProtectedRoute from './modules/auth/components/ProtectedRoute';
import RootRedirect from './modules/auth/components/RootRedirect';
import PortalPage from './modules/auth/pages/PortalPage';

import InventoryDashboard from './modules/inventory/InventoryDashboard';
import InventoryBatchesReadOnlyPage from './modules/inventory/pages/InventoryBatchesReadOnlyPage';
import PurchasesDashboard from './modules/purchases/PurchasesDashboard';
import PosScreen from './modules/pos/PosScreen';
import FinancialDashboard from './modules/financial/FinancialDashboard';

import WarehouseLayout from './modules/warehouse/WarehouseLayout';
import WarehouseDashboard from './modules/warehouse/pages/WarehouseDashboard';
import ReceiptsPage from './modules/warehouse/pages/ReceiptsPage';
import SupplierReceiptsPage from './modules/warehouse/pages/SupplierReceiptsPage';
import WarehouseBranchesPage from './modules/warehouse/pages/WarehouseBranchesPage';
import NodeStockPage from './modules/warehouse/pages/NodeStockPage';
import StockRequestsPage from './modules/warehouse/pages/StockRequestsPage';
import { InventoryReceivingPage } from './modules/inventory/InventoryReceivingPage';
import { WarehouseDispatchesPage } from './modules/warehouse/pages/WarehouseDispatchesPage';
import AssignEmployee from './modules/admin/pages/AssignEmployee';
import { PurchaseReturnsPage } from './modules/purchases/pages/PurchaseReturnsPage';
import { WarehouseReturnsPage } from './modules/warehouse/pages/WarehouseReturnsPage';
import ProductRequestsPage from './modules/warehouse/pages/ProductRequestsPage';
import WarehouseStockPage from './modules/warehouse/pages/WarehouseStockPage';
import WarehouseManagementPage from './modules/warehouse/pages/WarehouseManagementPage';

import { queryClient } from './lib/query/config';

function App() {
  return (
    <QueryClientProvider client={queryClient}>
      <AuthProvider>
        <BrowserRouter>
          <Routes>
            <Route path="/login" element={<LoginPage />} />
            <Route path="/unauthorized" element={<UnauthorizedPage />} />

            <Route path="/" element={<RootRedirect />} />

            <Route element={<ProtectedRoute allowedRoles={[]} />}>
              <Route path="/portal" element={<PortalPage />} />
            </Route>

            <Route element={<ProtectedRoute allowedRoles={['PHARMACIST', 'GENERAL_MANAGER', 'ADMIN']} />}>
              <Route path="/pos" element={<PosScreen />} />
            </Route>

            <Route element={<ProtectedRoute allowedRoles={['INVENTORY_MANAGER', 'GENERAL_MANAGER', 'ADMIN']} />}>
              <Route path="/inventory" element={<InventoryDashboard />} />
              <Route path="/inventory/dashboard" element={<Navigate to="/inventory" replace />} />
              <Route path="/inventory/batches" element={<InventoryBatchesReadOnlyPage />} />
            </Route>

            <Route element={<ProtectedRoute allowedRoles={['PURCHASES_OFFICER', 'GENERAL_MANAGER', 'ADMIN']} />}>
              <Route path="/purchases" element={<PurchasesDashboard />} />
              <Route path="/purchases/dashboard" element={<Navigate to="/purchases" replace />} />
              <Route path="/purchases/returns" element={<PurchaseReturnsPage />} />
            </Route>

            <Route element={<ProtectedRoute allowedRoles={['FINANCIAL_MANAGER', 'ACCOUNTANT', 'GENERAL_MANAGER', 'ADMIN']} />}>
              <Route path="/financial" element={<FinancialDashboard />} />
            </Route>

            <Route element={<ProtectedRoute allowedRoles={['WAREHOUSE_CLERK', 'GENERAL_MANAGER', 'ADMIN']} />}>
              <Route path="/warehouse" element={<WarehouseLayout />}>
                <Route index element={<WarehouseDashboard />} />
                <Route path="stock" element={<WarehouseStockPage />} />
                <Route path="receipts" element={<ReceiptsPage />} />
                <Route path="supplier-receipts" element={<SupplierReceiptsPage />} />
                <Route path="dispatches" element={<WarehouseDispatchesPage />} />
                <Route path="nodes" element={<WarehouseBranchesPage />} />
                <Route path="nodes/:nodeId/stock" element={<NodeStockPage />} />
                <Route path="requests" element={<StockRequestsPage />} />
                <Route path="returns" element={<WarehouseReturnsPage />} />
                <Route path="products" element={<ProductRequestsPage />} />
                <Route path="product-requests" element={<ProductRequestsPage />} />
                <Route path="manage" element={<WarehouseManagementPage />} />
              </Route>
            </Route>

            <Route element={<ProtectedRoute allowedRoles={['ADMIN', 'GENERAL_MANAGER', 'ROLE_ADMIN', 'ROLE_GENERAL_MANAGER']} />}>
              <Route path="/admin/assign-employee" element={<AssignEmployee />} />
            </Route>
          </Routes>
        </BrowserRouter>
        <Toaster position="top-center" richColors />
      </AuthProvider>
    </QueryClientProvider>
  );
}

export default App;
