# Purchase Order Backend - Implementation Guide

## Overview

The Purchase Order backend has been refactored to match the detailed specification with full delivery time calculation and status management.

## Database Schema

The `purchase_order` table structure:
- `po_id` (bigint) - Primary key
- `po_number` (integer) - PO reference number (formatted as PO-XXXX in API)
- `order_date` (date) - Date PO was created
- `expected_date` (date) - Supplier promised delivery date
- `supplier_id` (integer) - Foreign key to supplier
- `requested_by` (integer) - User ID who created the PO
- `status` (varchar) - PENDING, APPROVED, CONVERTED, CANCELLED, COMPLETED
- `total_amount` (integer) - PO total in base currency units

## API Endpoints

### GET /api/purchase-orders
Returns all purchase orders with calculated delivery metrics.

**Response Example:**
```json
[
  {
    "poId": 1,
    "poNumber": "PO-1001",
    "orderDate": "2024-12-11",
    "expectedDate": null,
    "totalAmount": 12500,
    "status": "PENDING",
    "supplierId": 1,
    "supplierName": "PharmaCorp International",
    "requestedBy": 1,
    "requestedByName": "User 1",
    "deliveryTimeDays": null,
    "deliveryStatus": "N/A",
    "daysRemaining": null,
    "daysDelayed": null,
    "canApprove": true,
    "canCancel": true,
    "isLocked": false
  },
  {
    "poId": 2,
    "poNumber": "PO-1002",
    "orderDate": "2024-12-08",
    "expectedDate": "2024-12-23",
    "totalAmount": 8750,
    "status": "APPROVED",
    "supplierId": 2,
    "supplierName": "MediSupply Europe",
    "requestedBy": 1,
    "requestedByName": "User 1",
    "deliveryTimeDays": 15,
    "deliveryStatus": "On Time",
    "daysRemaining": 10,
    "daysDelayed": null,
    "canApprove": false,
    "canCancel": false,
    "isLocked": false
  }
]
```

### GET /api/purchase-orders/{id}
Returns a specific purchase order by ID.

### POST /api/purchase-orders/{id}/approve
Approves a PENDING purchase order (changes status to APPROVED).

**Requirements:**
- Order must be in PENDING status
- Sets expected_date if not already set

### POST /api/purchase-orders/{id}/cancel
Cancels a PENDING purchase order (changes status to CANCELLED).

**Requirements:**
- Order must be in PENDING status

## Delivery Time Calculation Logic

### For APPROVED Orders:
1. **Delivery Time (Days)** = `expected_date - order_date`
2. **Delivery Status**:
   - "On Time" - if `current_date < expected_date` (shows days remaining)
   - "Due Today" - if `current_date = expected_date`
   - "Delayed" - if `current_date > expected_date` (shows days delayed)

### For Other Statuses:
- **PENDING**: No delivery time calculated (N/A)
- **CONVERTED**: Shows "In Progress"
- **COMPLETED**: Shows "Completed"
- **CANCELLED**: Shows "Cancelled"

## Status Behavior

| Status | Can Approve | Can Cancel | Is Locked | Delivery Time |
|--------|-------------|------------|-----------|---------------|
| PENDING | ✅ | ✅ | ❌ | N/A |
| APPROVED | ❌ | ❌ | ❌ | Calculated |
| CONVERTED | ❌ | ❌ | ✅ | In Progress |
| COMPLETED | ❌ | ❌ | ✅ | Completed |
| CANCELLED | ❌ | ❌ | ✅ | Cancelled |

## Test Data

Run the test data script to insert 10 sample purchase orders covering all scenarios:

```bash
psql -U postgres -d pharmacy -f purchase_order_test_data.sql
```

The test data includes:
1. PENDING order (can be approved/cancelled)
2. APPROVED - On Time (10 days remaining)
3. APPROVED - Due Today
4. APPROVED - Delayed (3 days late)
5. CONVERTED - In Progress
6. COMPLETED - Historical
7. CANCELLED - Voided
8. APPROVED - Short lead time (7 days)
9. APPROVED - Long lead time (30 days)
10. PENDING - Recent

## Testing

### Test the API:
```bash
# Get all purchase orders
curl http://localhost:8080/api/purchase-orders

# Get specific order
curl http://localhost:8080/api/purchase-orders/1

# Approve a pending order
curl -X POST http://localhost:8080/api/purchase-orders/1/approve

# Cancel a pending order
curl -X POST http://localhost:8080/api/purchase-orders/1/cancel
```

## Frontend Integration

The DTO provides all fields needed for the frontend:
- Formatted PO number (PO-XXXX)
- Supplier name (from join)
- Delivery status with countdown/delay indicators
- Action flags (canApprove, canCancel, isLocked)
- Calculated metrics (deliveryTimeDays, daysRemaining, daysDelayed)

## Notes

- PO numbers are stored as integers in the database but formatted as "PO-XXXX" in the API response
- total_amount is stored as integer (base currency units)
- Delivery time calculation only applies to APPROVED, CONVERTED, or COMPLETED orders
- PENDING orders have no expected_date and show "N/A" for delivery status

