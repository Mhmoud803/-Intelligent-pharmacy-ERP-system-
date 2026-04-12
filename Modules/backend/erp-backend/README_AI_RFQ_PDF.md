# AI-Powered RFQ PDF Ingestion Feature

## Overview

This feature allows procurement officers to upload supplier quotation PDFs and automatically extract structured RFQ data using AI (LLaMA).

## Architecture

### Backend Components

1. **PDFExtractionService** (`com.erp.purchases.service.pdf`)
   - Extracts text from PDF files using Apache PDFBox
   - Validates file type and size (max 10MB)
   - Returns raw text for AI processing

2. **LLaMAService** (`com.erp.purchases.service.ai`)
   - Integrates with LLaMA/Ollama API
   - Constructs prompts for data extraction
   - Parses and validates JSON responses
   - Returns structured `ExtractedRFQDTO`

3. **RFQPDFService** (`com.erp.purchases.service.rfq`)
   - Orchestrates PDF extraction and AI processing
   - Handles confirmation and database persistence
   - Updates RFQ status to QUOTED

4. **RFQPDFController** (`com.erp.purchases.controller.rfq`)
   - `POST /api/rfq/{rfqId}/upload-pdf` - Upload PDF and extract data
   - `POST /api/rfq/{rfqId}/confirm-extraction` - Confirm and save extracted data

### Database Schema

**rfq_quotation** table:
- Stores supplier quotation header information
- Links to RFQ via `rfq_id`
- Contains totals, dates, currency, lead time

**rfq_quotation_item** table:
- Stores line items from quotation
- Links to quotation via `quotation_id`
- Contains product details, quantities, prices

### Frontend Components

1. **RFQPDFUploadModal** (`RFQPDFUploadModal.tsx`)
   - File upload interface
   - Preview/edit extracted data
   - Approve/Reject actions

2. **PriceQuotations** (updated)
   - Added "رفع PDF" button to each RFQ row
   - Opens upload modal
   - Refreshes list after successful upload

## Configuration

### LLaMA/Ollama Setup

1. Install Ollama: https://ollama.ai
2. Pull a model: `ollama pull llama2` (or llama3, mistral, etc.)
3. Start Ollama: `ollama serve` (runs on port 11434 by default)

### Application Configuration

In `application.yml`:
```yaml
llama:
  api:
    url: ${LLAMA_API_URL:http://localhost:11434/api/generate}
    key: ${LLAMA_API_KEY:}
    model: ${LLAMA_MODEL:llama2}
```

## API Endpoints

### POST /api/rfq/{rfqId}/upload-pdf

**Request:**
- Content-Type: `multipart/form-data`
- Parameter: `file` (PDF file, max 10MB)

**Response:**
```json
{
  "supplierName": "PharmaCorp International",
  "rfqNumber": "RFQ-2024-001",
  "quotationDate": "2024-12-13",
  "currency": "USD",
  "items": [
    {
      "productName": "Paracetamol 500mg",
      "quantity": 1000,
      "unitPrice": 0.50,
      "totalPrice": 500.00
    }
  ],
  "subtotal": 500.00,
  "tax": 50.00,
  "grandTotal": 550.00,
  "deliveryLeadTimeDays": 14
}
```

### POST /api/rfq/{rfqId}/confirm-extraction

**Request:**
- Content-Type: `application/json`
- Body: `ExtractedRFQDTO` (same as upload response, possibly edited)

**Response:**
- Saved `RFQQuotation` entity

## Workflow

1. User clicks "رفع PDF" button on an RFQ
2. Modal opens, user selects PDF file
3. User clicks "Extract Data from PDF"
4. Backend:
   - Extracts text from PDF
   - Sends to LLaMA for extraction
   - Returns structured JSON
5. Frontend displays extracted data in editable form
6. User reviews and edits if needed
7. User clicks "Approve & Save" or "Reject"
8. If approved:
   - Data saved to database
   - RFQ status updated to QUOTED
   - Modal closes, list refreshes

## Error Handling

- **Invalid PDF**: Returns 400 Bad Request
- **PDF too large**: Returns 400 Bad Request
- **LLaMA API unavailable**: Returns 500 with clear error message
- **Invalid JSON from AI**: Returns 500 with parsing error
- **Missing required fields**: Returns 500 with validation error

## Testing

### Test with Sample PDF

1. Create a sample supplier quotation PDF
2. Upload via frontend or use curl:
```bash
curl -X POST http://localhost:8080/api/rfq/1/upload-pdf \
  -F "file=@quotation.pdf"
```

### Test LLaMA Connection

```bash
curl http://localhost:11434/api/generate \
  -d '{"model": "llama2", "prompt": "Hello", "stream": false}'
```

## Dependencies

- **Apache PDFBox 3.0.0**: PDF text extraction
- **Spring WebFlux**: Reactive HTTP client for LLaMA API
- **Jackson**: JSON parsing

## Notes

- PDFs are processed in memory, not stored permanently
- LLaMA API must be running for extraction to work
- Extracted data is validated before saving
- All database operations are transactional

