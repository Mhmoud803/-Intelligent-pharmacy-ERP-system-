# Frontend-Backend Integration Guide

## Overview
This React frontend has been connected to the Spring Boot backend API. All components now fetch real data from the backend instead of using static placeholders.

## What's Been Integrated

### ✅ Completed Integrations

1. **SuppliersTable Component**
   - ✅ Fetches all suppliers from `/api/suppliers`
   - ✅ Search functionality (by name and phone)
   - ✅ Loading and error states
   - ✅ Real-time data display

2. **PriceQuotations Component**
   - ✅ Fetches all RFQs from `/api/rfq`
   - ✅ Create new RFQ
   - ✅ Convert RFQ to Purchase Order
   - ✅ Filter by status
   - ✅ Loading and error states

3. **PurchasesDashboard Component**
   - ✅ Real-time KPI counts from backend
   - ✅ Supplier count
   - ✅ RFQ counts (active, converted, total)

4. **API Service (`src/services/api.ts`)**
   - ✅ Centralized API client with authentication
   - ✅ Supplier API methods
   - ✅ RFQ API methods
   - ✅ Error handling and interceptors

## Setup Instructions

### 1. Install Dependencies
```bash
cd Front
npm install
```

### 2. Start Backend First
```bash
# In the root directory
cd /home/mahmoud/ERP
mvn spring-boot:run
```

Backend should be running on: `http://localhost:8080`

### 3. Start Frontend
```bash
cd Front
npm run dev
```

Frontend will run on: `http://localhost:3000` (or port specified in vite.config.ts)

## API Configuration

### Authentication
The API service uses HTTP Basic Authentication:
- Username: `supplier_manager`
- Password: `password`

This is configured in `src/services/api.ts`:
```typescript
auth: {
  username: 'supplier_manager',
  password: 'password'
}
```

### API Base URL
Default: `http://localhost:8080/api`

To change the API URL, edit `src/services/api.ts`:
```typescript
const API_BASE_URL = 'http://your-backend-url:8080/api';
```

## Component Updates

### SuppliersTable
- **GET** `/api/suppliers` - Fetch all suppliers
- **GET** `/api/suppliers/search?name=&phone=` - Search suppliers
- Real-time data with loading states
- Error handling with retry functionality

### PriceQuotations
- **GET** `/api/rfq` - Fetch all RFQs
- **POST** `/api/rfq` - Create new RFQ
- **POST** `/api/rfq/{id}/convert-to-po` - Convert RFQ to PO
- Status filtering (DRAFT, PENDING_APPROVAL, CONVERTED)
- Real-time updates after actions

### PurchasesDashboard
- Fetches supplier and RFQ counts
- Real-time KPI updates
- Links to other pages

## Data Mapping

### Backend to Frontend Mapping

**Suppliers:**
- Backend: `supplierId`, `supplierName`, `supplierEmail`, etc.
- Frontend: Maps to `id`, `name`, `email`, etc.
- Performance score calculated from rating (0-5 → 0-100)

**RFQs:**
- Backend: `rfqId`, `status`, `items[]`, etc.
- Frontend: Maps to quotation format with Arabic labels
- Status mapping: DRAFT/PENDING_APPROVAL → "في الانتظار", CONVERTED → "تم الترسية"

## Error Handling

All components include:
- ✅ Loading states (spinner while fetching)
- ✅ Error messages (displayed to user)
- ✅ Retry functionality
- ✅ Toast notifications (using Sonner)

## CORS Configuration

CORS is already configured in the backend (`CorsConfig.java`) to allow requests from:
- `http://localhost:3000`
- `http://localhost:5173` (Vite default)
- `http://localhost:4200` (Angular default)

## Testing the Integration

1. **Test Suppliers:**
   - Navigate to Suppliers page
   - Should see suppliers from backend
   - Try searching by name or phone
   - Click "View" to see supplier details

2. **Test RFQs:**
   - Navigate to Price Quotations page
   - Should see RFQs from backend
   - Click "طلب عرض سعر جديد" to create new RFQ
   - Try converting RFQ to PO (if RFQ has items)

3. **Test Dashboard:**
   - Check KPI cards show real counts
   - Click KPI cards to navigate to related pages

## Troubleshooting

### Frontend can't connect to backend
- ✅ Check backend is running on port 8080
- ✅ Check CORS configuration in backend
- ✅ Verify API_BASE_URL in `api.ts`

### Authentication errors
- ✅ Verify username/password in `api.ts`
- ✅ Check backend security configuration

### No data showing
- ✅ Check browser console for errors
- ✅ Verify backend has data (use Postman/curl)
- ✅ Check network tab in browser DevTools

### CORS errors
- ✅ Ensure backend `CorsConfig.java` allows your frontend origin
- ✅ Check backend logs for CORS issues

## Next Steps

### Components Still Using Static Data
- PurchaseOrders (needs PO API endpoints)
- WarehouseRequests (needs warehouse API)
- GoodsReceipt (needs GRN API)
- ReturnsManagement (needs returns API)

These can be integrated once corresponding backend endpoints are available.

## API Endpoints Used

### Suppliers
- `GET /api/suppliers` - List all suppliers
- `GET /api/suppliers/{id}` - Get supplier by ID
- `GET /api/suppliers/search` - Search suppliers
- `POST /api/suppliers` - Create supplier
- `PUT /api/suppliers/{id}` - Update supplier
- `PATCH /api/suppliers/{id}/status` - Change status

### RFQs
- `GET /api/rfq` - List all RFQs
- `GET /api/rfq/{id}` - Get RFQ by ID
- `POST /api/rfq` - Create RFQ
- `POST /api/rfq/{id}/items` - Add item to RFQ
- `PUT /api/rfq/items/{itemId}` - Update RFQ item
- `DELETE /api/rfq/items/{itemId}` - Delete RFQ item
- `POST /api/rfq/{id}/convert-to-po` - Convert RFQ to PO

## Notes

- All API calls use Axios with interceptors for error handling
- Toast notifications provide user feedback for all actions
- Loading states prevent user interaction during API calls
- Error states allow users to retry failed operations

