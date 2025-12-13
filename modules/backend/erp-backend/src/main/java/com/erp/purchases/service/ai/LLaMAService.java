package com.erp.purchases.service.ai;

import com.erp.purchases.dto.rfq.ExtractedRFQDTO;
import com.erp.purchases.dto.rfq.ExtractedRFQItemDTO;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Service for interacting with LLaMA AI model to extract structured data from text
 */
@Service
public class LLaMAService {

    private static final Logger logger = LoggerFactory.getLogger(LLaMAService.class);
    private final WebClient webClient;
    private final ObjectMapper objectMapper;
    private final String llamaApiUrl;
    private final String llamaApiKey;
    private final String llamaModel;

    // JSON Schema for validation
    private static final String JSON_SCHEMA = """
        {
          "type": "object",
          "properties": {
            "supplier_name": {"type": "string"},
            "rfq_number": {"type": "string"},
            "quotation_date": {"type": "string", "format": "date"},
            "currency": {"type": "string"},
            "items": {
              "type": "array",
              "items": {
                "type": "object",
                "properties": {
                  "product_name": {"type": "string"},
                  "quantity": {"type": "number"},
                  "unit_price": {"type": "number"},
                  "total_price": {"type": "number"}
                },
                "required": ["product_name", "quantity", "unit_price", "total_price"]
              }
            },
            "subtotal": {"type": "number"},
            "tax": {"type": "number"},
            "grand_total": {"type": "number"},
            "delivery_lead_time_days": {"type": "number"}
          },
          "required": ["supplier_name", "items", "grand_total"]
        }
        """;

    public LLaMAService(
            @Value("${llama.api.url:http://localhost:11434/api/generate}") String llamaApiUrl,
            @Value("${llama.api.key:}") String llamaApiKey,
            @Value("${llama.api.model:llama2}") String llamaModel,
            ObjectMapper objectMapper) {
        this.llamaApiUrl = llamaApiUrl;
        this.llamaApiKey = llamaApiKey;
        this.llamaModel = llamaModel;
        this.objectMapper = objectMapper;
        this.webClient = WebClient.builder()
                .baseUrl(llamaApiUrl)
                .build();
    }

    /**
     * Extracts structured RFQ data from text using LLaMA
     *
     * @param extractedText Text extracted from PDF
     * @return Extracted RFQ data
     * @throws Exception if extraction fails or returns invalid data
     */
    public ExtractedRFQDTO extractRFQData(String extractedText) throws Exception {
        String prompt = buildPrompt(extractedText);
        logger.info("Sending prompt to LLaMA API");

        try {
            // Call LLaMA API
            String jsonResponse = callLLaMAAPI(prompt);
            logger.info("Received response from LLaMA: {}", jsonResponse.substring(0, Math.min(200, jsonResponse.length())));

            // Parse JSON response
            ExtractedRFQDTO extractedData = parseJSONResponse(jsonResponse);
            
            // Validate extracted data
            validateExtractedData(extractedData);

            return extractedData;
        } catch (Exception e) {
            logger.error("Error extracting RFQ data from LLaMA", e);
            throw new Exception("Failed to extract RFQ data: " + e.getMessage(), e);
        }
    }

    /**
     * Builds the prompt for LLaMA
     */
    private String buildPrompt(String extractedText) {
        return """
            You are a procurement data extraction agent.
            Extract structured RFQ quotation data from the following text.
            Return ONLY valid JSON following this schema exactly.
            Do not include explanations or extra text.
            
            Required JSON Schema:
            {
              "supplier_name": "string",
              "rfq_number": "string",
              "quotation_date": "YYYY-MM-DD",
              "currency": "string",
              "items": [
                {
                  "product_name": "string",
                  "quantity": number,
                  "unit_price": number,
                  "total_price": number
                }
              ],
              "subtotal": number,
              "tax": number,
              "grand_total": number,
              "delivery_lead_time_days": number
            }
            
            Extracted Text:
            %s
            
            Return ONLY the JSON object, nothing else.
            """.formatted(extractedText);
    }

    /**
     * Calls LLaMA API to extract data
     */
    private String callLLaMAAPI(String prompt) {
        // Prepare request body for Ollama/LLaMA API
        Map<String, Object> requestBody = Map.of(
            "model", llamaModel,
            "prompt", prompt,
            "stream", false,
            "format", "json"
        );

        try {
            // For Ollama API (local LLaMA)
            Mono<Map> response = webClient.post()
                    .uri(llamaApiUrl)
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(requestBody)
                    .retrieve()
                    .bodyToMono(Map.class);

            Map<String, Object> result = response.block();
            
            if (result == null) {
                throw new Exception("LLaMA API returned null response");
            }

            // Extract response text from Ollama format
            String responseText = (String) result.get("response");
            if (responseText == null || responseText.trim().isEmpty()) {
                throw new Exception("LLaMA API returned empty response");
            }

            return responseText.trim();
        } catch (Exception e) {
            logger.error("Error calling LLaMA API", e);
            throw new RuntimeException("Failed to call LLaMA API: " + e.getMessage(), e);
        }
    }

    /**
     * Parses JSON response from LLaMA
     */
    private ExtractedRFQDTO parseJSONResponse(String jsonResponse) throws Exception {
        try {
            // Clean JSON response (remove markdown code blocks if present)
            String cleanedJson = jsonResponse.trim();
            if (cleanedJson.startsWith("```json")) {
                cleanedJson = cleanedJson.substring(7);
            }
            if (cleanedJson.startsWith("```")) {
                cleanedJson = cleanedJson.substring(3);
            }
            if (cleanedJson.endsWith("```")) {
                cleanedJson = cleanedJson.substring(0, cleanedJson.length() - 3);
            }
            cleanedJson = cleanedJson.trim();

            // Parse JSON
            Map<String, Object> jsonMap = objectMapper.readValue(cleanedJson, Map.class);

            // Build DTO
            ExtractedRFQDTO dto = new ExtractedRFQDTO();
            dto.setSupplierName((String) jsonMap.get("supplier_name"));
            dto.setRfqNumber((String) jsonMap.get("rfq_number"));
            
            // Parse date
            if (jsonMap.get("quotation_date") != null) {
                String dateStr = jsonMap.get("quotation_date").toString();
                try {
                    dto.setQuotationDate(LocalDate.parse(dateStr, DateTimeFormatter.ISO_DATE));
                } catch (Exception e) {
                    logger.warn("Failed to parse date: {}", dateStr);
                    dto.setQuotationDate(LocalDate.now());
                }
            } else {
                dto.setQuotationDate(LocalDate.now());
            }

            dto.setCurrency((String) jsonMap.get("currency"));
            
            // Parse items
            List<ExtractedRFQItemDTO> items = new ArrayList<>();
            if (jsonMap.get("items") instanceof List) {
                List<Map<String, Object>> itemsList = (List<Map<String, Object>>) jsonMap.get("items");
                for (Map<String, Object> itemMap : itemsList) {
                    ExtractedRFQItemDTO item = new ExtractedRFQItemDTO();
                    item.setProductName((String) itemMap.get("product_name"));
                    
                    // Handle quantity
                    Object qtyObj = itemMap.get("quantity");
                    if (qtyObj instanceof Number) {
                        item.setQuantity(((Number) qtyObj).intValue());
                    } else if (qtyObj != null) {
                        item.setQuantity(Integer.parseInt(qtyObj.toString()));
                    }
                    
                    // Handle prices
                    item.setUnitPrice(parseBigDecimal(itemMap.get("unit_price")));
                    item.setTotalPrice(parseBigDecimal(itemMap.get("total_price")));
                    
                    items.add(item);
                }
            }
            dto.setItems(items);

            // Parse totals
            dto.setSubtotal(parseBigDecimal(jsonMap.get("subtotal")));
            dto.setTax(parseBigDecimal(jsonMap.get("tax")));
            dto.setGrandTotal(parseBigDecimal(jsonMap.get("grand_total")));
            
            // Handle delivery lead time
            Object leadTimeObj = jsonMap.get("delivery_lead_time_days");
            if (leadTimeObj instanceof Number) {
                dto.setDeliveryLeadTimeDays(((Number) leadTimeObj).intValue());
            } else if (leadTimeObj != null) {
                try {
                    dto.setDeliveryLeadTimeDays(Integer.parseInt(leadTimeObj.toString()));
                } catch (NumberFormatException e) {
                    logger.warn("Failed to parse delivery_lead_time_days: {}", leadTimeObj);
                }
            }

            return dto;
        } catch (Exception e) {
            logger.error("Error parsing JSON response from LLaMA", e);
            throw new Exception("Failed to parse JSON response: " + e.getMessage(), e);
        }
    }

    /**
     * Helper to parse BigDecimal from various number types
     */
    private BigDecimal parseBigDecimal(Object value) {
        if (value == null) {
            return BigDecimal.ZERO;
        }
        if (value instanceof BigDecimal) {
            return (BigDecimal) value;
        }
        if (value instanceof Number) {
            return BigDecimal.valueOf(((Number) value).doubleValue());
        }
        try {
            return new BigDecimal(value.toString());
        } catch (Exception e) {
            logger.warn("Failed to parse BigDecimal from: {}", value);
            return BigDecimal.ZERO;
        }
    }

    /**
     * Validates extracted data
     */
    private void validateExtractedData(ExtractedRFQDTO data) throws Exception {
        if (data.getSupplierName() == null || data.getSupplierName().trim().isEmpty()) {
            throw new Exception("Supplier name is required");
        }
        if (data.getItems() == null || data.getItems().isEmpty()) {
            throw new Exception("At least one item is required");
        }
        if (data.getGrandTotal() == null || data.getGrandTotal().compareTo(BigDecimal.ZERO) <= 0) {
            throw new Exception("Grand total must be greater than zero");
        }
        
        // Validate items
        for (ExtractedRFQItemDTO item : data.getItems()) {
            if (item.getProductName() == null || item.getProductName().trim().isEmpty()) {
                throw new Exception("Product name is required for all items");
            }
            if (item.getQuantity() == null || item.getQuantity() <= 0) {
                throw new Exception("Quantity must be greater than zero for all items");
            }
            if (item.getUnitPrice() == null || item.getUnitPrice().compareTo(BigDecimal.ZERO) <= 0) {
                throw new Exception("Unit price must be greater than zero for all items");
            }
        }
    }
}

