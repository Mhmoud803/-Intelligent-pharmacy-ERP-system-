import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom';
import { QueryClientProvider } from '@tanstack/react-query';
import { Toaster } from 'sonner';
import LandingPage from './components/LandingPage';
import InventoryDashboard from './modules/inventory/InventoryDashboard';
import PurchasesDashboard from './modules/purchases/PurchasesDashboard';
import WarehouseLayout from './modules/warehouse/WarehouseLayout';
import WarehouseDashboard from './modules/warehouse/pages/WarehouseDashboard';
import ReceiptsPage from './modules/warehouse/pages/ReceiptsPage';
import TransfersPage from './modules/warehouse/pages/TransfersPage';
import ReorderPage from './modules/warehouse/pages/ReorderPage';
import NodesPage from './modules/warehouse/pages/NodesPage';
import NodeStockPage from './modules/warehouse/pages/NodeStockPage';
import StockRequestsPage from './modules/warehouse/pages/StockRequestsPage';
import { queryClient } from './lib/query/config';

function App() {
  return (
    <QueryClientProvider client={queryClient}>
      <BrowserRouter>
        <Routes>
          <Route path="/" element={<LandingPage />} />
          <Route path="/inventory/dashboard" element={<InventoryDashboard />} />
          <Route path="/purchases/dashboard" element={<PurchasesDashboard />} />
          <Route path="/warehouse" element={<WarehouseLayout />}>
            <Route index element={<WarehouseDashboard />} />
            <Route path="receipts" element={<ReceiptsPage />} />
            <Route path="transfers" element={<TransfersPage />} />
            <Route path="reorder" element={<ReorderPage />} />
            <Route path="nodes" element={<NodesPage />} />
            <Route path="nodes/:nodeId/stock" element={<NodeStockPage />} />
            <Route path="requests" element={<StockRequestsPage />} />
          </Route>
        </Routes>
      </BrowserRouter>
      <Toaster position="top-center" richColors />
    </QueryClientProvider>
  );
}

export default App;

