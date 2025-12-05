import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom';
import { QueryClientProvider } from '@tanstack/react-query';
import { Toaster } from 'sonner';
import LandingPage from './components/LandingPage';
import InventoryDashboard from './modules/inventory/InventoryDashboard';
import PurchasesDashboard from './modules/purchases/PurchasesDashboard';
import { queryClient } from './lib/query/config';

function App() {
  return (
    <QueryClientProvider client={queryClient}>
      <BrowserRouter>
        <Routes>
          <Route path="/" element={<LandingPage />} />
          <Route path="/inventory/dashboard" element={<InventoryDashboard />} />
          <Route path="/purchases/dashboard" element={<PurchasesDashboard />} />
        </Routes>
      </BrowserRouter>
      <Toaster position="top-center" richColors />
    </QueryClientProvider>
  );
}

export default App;

