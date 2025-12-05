import { useState } from 'react';
import { Toaster } from 'sonner';
import { Sidebar } from './components/Sidebar';
import { TopNav } from './components/TopNav';
import { PurchasesDashboard as PurchasesDashboardComponent } from './components/PurchasesDashboard';
import { PriceQuotations } from './components/PriceQuotations';
import { PurchaseOrders } from './components/PurchaseOrders';
import { WarehouseRequests } from './components/WarehouseRequests';
import { GoodsReceipt } from './components/GoodsReceipt';
import { ReturnsManagement } from './components/ReturnsManagement';
import { SupplierAnalytics } from './components/SupplierAnalytics';
import { SupplyChainReports } from './components/SupplyChainReports';
import { AIForecasting } from './components/AIForecasting';

export default function PurchasesDashboard() {
  const [activePage, setActivePage] = useState('dashboard');

  const renderPage = () => {
    switch (activePage) {
      case 'dashboard':
        return <PurchasesDashboardComponent setActivePage={setActivePage} />;
      case 'warehouse-requests':
        return <WarehouseRequests />;
      case 'quotations':
        return <PriceQuotations />;
      case 'purchase-orders':
        return <PurchaseOrders />;
      case 'goods-receipt':
        return <GoodsReceipt />;
      case 'returns':
        return <ReturnsManagement />;
      case 'suppliers':
        return <SupplierAnalytics />;
      case 'reports':
        return <SupplyChainReports />;
      case 'ai-forecasting':
        return <AIForecasting />;
      default:
        return <PurchasesDashboardComponent setActivePage={setActivePage} />;
    }
  };

  return (
    <div className="flex h-screen bg-gray-50" dir="rtl">
      <Toaster position="top-right" richColors />
      <Sidebar activePage={activePage} setActivePage={setActivePage} />
      <div className="flex-1 flex flex-col overflow-hidden">
        <TopNav />
        <main className="flex-1 overflow-y-auto p-6">
          {renderPage()}
        </main>
      </div>
    </div>
  );
}
