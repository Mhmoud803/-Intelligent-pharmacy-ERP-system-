# Supplier Management Module - API Specification

## Base URL
```
http://localhost:8080/api
```

## Authentication
All endpoints require HTTP Basic Authentication with role `SUPPLIER_MANAGER`.

Default credentials:
- Username: `supplier_manager`
- Password: `password`

---

## Supplier APIs

### 1. Create Supplier
**POST** `/api/suppliers`

**Request Body:**
```json
{
  "supplierName": "ABC Pharmaceuticals",
  "supplierPhone": "+1234567890",
  "supplierEmail": "contact@abcpharma.com",
  "country": "USA",
  "rating": 4.5,
  "currency": "USD"
}
```

**Response:** `201 Created`
```json
{
  "supplierId": 1,
  "supplierName": "ABC Pharmaceuticals",
  "supplierPhone": "+1234567890",
  "supplierEmail": "contact@abcpharma.com",
  "country": "USA",
  "rating": 4.5,
  "currency": "USD",
  "activeStatus": "ACTIVE"
}
```

**Business Rules:**
- Email must be unique
- Country and currency are required
- Rating must be between 0-5

---

### 2. Get All Suppliers
**GET** `/api/suppliers`

**Response:** `200 OK`
```json
[
  {
    "supplierId": 1,
    "supplierName": "ABC Pharmaceuticals",
    ...
  }
]
```

---

### 3. Get Supplier by ID
**GET** `/api/suppliers/{id}`

**Response:** `200 OK`
```json
{
  "supplierId": 1,
  "supplierName": "ABC Pharmaceuticals",
  ...
}
```

---

### 4. Update Supplier
**PUT** `/api/suppliers/{id}`

**Request Body:**
```json
{
  "supplierName": "Updated Name",
  "rating": 4.8
}
```
*All fields are optional*

**Response:** `200 OK`

---

### 5. Change Supplier Status
**PATCH** `/api/suppliers/{id}/status?active=true`

**Query Parameters:**
- `active`: boolean (true = ACTIVE, false = INACTIVE)

**Response:** `204 No Content`

**Business Rules:**
- Cannot deactivate supplier if linked to open RFQs (DRAFT or PENDING_APPROVAL)

---

### 6. Search Suppliers
**GET** `/api/suppliers/search?name=ABC&phone=123`

**Query Parameters:**
- `name`: optional, partial match (case-insensitive)
- `phone`: optional, partial match

**Response:** `200 OK`
```json
[
  {
    "supplierId": 1,
    "supplierName": "ABC Pharmaceuticals",
    ...
  }
]
```

---

## RFQ APIs

### 1. Create RFQ
**POST** `/api/rfq`

**Request Body:**
```json
{
  "userId": 1,
  "supplierId": 1
}
```
*supplierId is optional*

**Response:** `201 Created`
```json
{
  "rfqId": 1,
  "userId": 1,
  "createdDate": "2024-01-15",
  "status": "DRAFT",
  "supplierId": 1,
  "supplierName": "ABC Pharmaceuticals",
  "items": []
}
```

**Status Flow:** Created with status `DRAFT`

---

### 2. Get All RFQs
**GET** `/api/rfq`

**Response:** `200 OK`
```json
[
  {
    "rfqId": 1,
    "userId": 1,
    "createdDate": "2024-01-15",
    "status": "PENDING_APPROVAL",
    "items": [...]
  }
]
```

---

### 3. Get RFQ by ID
**GET** `/api/rfq/{id}`

**Response:** `200 OK`
```json
{
  "rfqId": 1,
  "userId": 1,
  "createdDate": "2024-01-15",
  "status": "PENDING_APPROVAL",
  "supplierId": 1,
  "supplierName": "ABC Pharmaceuticals",
  "items": [
    {
      "rfqItemId": 1,
      "rfqId": 1,
      "productId": 100,
      "qty": 50,
      "unitPrice": 10.50
    }
  ]
}
```

---

### 4. Add Item to RFQ
**POST** `/api/rfq/{id}/items`

**Request Body:**
```json
{
  "productId": 100,
  "qty": 50,
  "unitPrice": 10.50
}
```

**Response:** `201 Created`
```json
{
  "rfqItemId": 1,
  "rfqId": 1,
  "productId": 100,
  "qty": 50,
  "unitPrice": 10.50
}
```

**Business Rules:**
- Quantity must be > 0
- Product cannot be duplicated in same RFQ
- Status automatically changes to `PENDING_APPROVAL` after first item added

---

### 5. Update RFQ Item
**PUT** `/api/rfq/items/{itemId}`

**Request Body:**
```json
{
  "qty": 75,
  "unitPrice": 12.00
}
```
*All fields are optional*

**Response:** `200 OK`

---

### 6. Delete RFQ Item
**DELETE** `/api/rfq/items/{itemId}`

**Response:** `204 No Content`

**Business Rules:**
- If no items remain, status reverts to `DRAFT`

---

### 7. Convert RFQ to PO
**POST** `/api/rfq/{id}/convert-to-po`

**Response:** `201 Created`
```json
{
  "poId": 1,
  "rfqId": 1,
  "createdDate": "2024-01-15"
}
```

**Business Rules:**
- RFQ must have at least 1 item
- RFQ status automatically changes to `CONVERTED`
- Cannot convert if already converted

---

## Status Flow Diagram

### RFQ Status Flow:
```
DRAFT → (add items) → PENDING_APPROVAL → (convert) → CONVERTED
  ↑                                                      ↓
  └─────────────── (remove all items) ──────────────────┘
```

### Supplier Status:
- `ACTIVE`: Supplier is active and can be used
- `INACTIVE`: Supplier is deactivated (cannot be deactivated if has open RFQs)

---

## Error Responses

### 400 Bad Request
```json
{
  "error": "Business rule violation message"
}
```

### 404 Not Found
```json
{
  "error": "Resource not found message"
}
```

### Validation Errors (400)
```json
{
  "fieldName": "Validation error message"
}
```

---

## Business Rules Summary

### Supplier:
1. Email must be unique
2. Cannot deactivate if linked to open RFQs (DRAFT or PENDING_APPROVAL)
3. Rating must be 0-5
4. Country and currency are required

### RFQ:
1. Must have at least 1 item before conversion to PO
2. Status changes automatically:
   - `DRAFT` → after creation
   - `PENDING_APPROVAL` → after items added
   - `CONVERTED` → after PO creation
3. Cannot convert if already converted

### RFQ Items:
1. Quantity must be > 0
2. Product cannot be duplicated inside same RFQ

---

## Security

All endpoints require:
- HTTP Basic Authentication
- Role: `SUPPLIER_MANAGER`

Example using cURL:
```bash
curl -u supplier_manager:password \
  -H "Content-Type: application/json" \
  http://localhost:8080/api/suppliers
```

