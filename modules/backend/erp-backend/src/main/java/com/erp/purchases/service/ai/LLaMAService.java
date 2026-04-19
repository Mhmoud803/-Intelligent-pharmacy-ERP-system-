package com.erp.purchases.service.ai;

import com.erp.purchases.dto.rfq.ExtractedRFQDTO;
import com.erp.purchases.dto.rfq.ExtractedRFQItemDTO;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import reactor.netty.http.client.HttpClient;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Service for interacting with LLaMA AI model to extract structured data from text
 */
@Service
public class LLaMAService {

    private static final Logger logger = LoggerFactory.getLogger(LLaMAService.class);
    private static final int TIMEOUT_SECONDS = 120; // 2 minutes timeout for AI processing
    
    private final WebClient webClient;
    private final ObjectMapper objectMapper;
    private final String llamaApiUrl;
    private final String llamaApiKey;
    private final String llamaModel;

    // Store raw text for debugging
    private String lastRawResponse;
    private String lastExtractedText;

    public LLaMAService(
            @Value("${llama.api.url:http://localhost:11434/api/generate}") String llamaApiUrl,
            @Value("${llama.api.key:}") String llamaApiKey,
            @Value("${llama.api.model:llama2}") String llamaModel,
            ObjectMapper objectMapper) {
        this.llamaApiUrl = llamaApiUrl;
        this.llamaApiKey = llamaApiKey;
        this.llamaModel = llamaModel;
        this.objectMapper = objectMapper;
        
        // Configure WebClient with timeout
        HttpClient httpClient = HttpClient.create()
                .responseTimeout(Duration.ofSeconds(TIMEOUT_SECONDS));
        
        this.webClient = WebClient.builder()
                .clientConnector(new ReactorClientHttpConnector(httpClient))
                .build();
        
        logger.info("LLaMAService initialized with URL: {}, model: {}, timeout: {}s", 
                llamaApiUrl, llamaModel, TIMEOUT_SECONDS);
    }
    
    public String getLastRawResponse() {
        return lastRawResponse;
    }
    
    public String getLastExtractedText() {
        return lastExtractedText;
    }

    /**
     * Extracts structured RFQ data from text using LLaMA
     *
     * @param extractedText Text extracted from PDF
     * @return Extracted RFQ data
     * @throws Exception if extraction fails or returns invalid data
     */
    public ExtractedRFQDTO extractRFQData(String extractedText) throws Exception {
        this.lastExtractedText = extractedText;
        String prompt = buildPrompt(extractedText);
        logger.info("Sending prompt to LLaMA API (text length: {} chars)", extractedText.length());

        try {
            // Call LLaMA API
            String jsonResponse = callLLaMAAPI(prompt);
            this.lastRawResponse = jsonResponse;
            logger.info("Received response from LLaMA: {}", 
                    jsonResponse.substring(0, Math.min(500, jsonResponse.length())));

            // Parse JSON response with repair attempts
            ExtractedRFQDTO extractedData = parseJSONResponse(jsonResponse);
            normalizeExtractedData(extractedData);
            
            // Validate extracted data
            validateExtractedData(extractedData);

            logger.info("Successfully extracted RFQ data: supplier={}, items={}, total={}", 
                    extractedData.getSupplierName(), 
                    extractedData.getItems().size(),
                    extractedData.getGrandTotal());

            return extractedData;
        } catch (Exception e) {
            logger.error("Error extracting RFQ data from LLaMA: {}", e.getMessage());
            logger.debug("Last raw response: {}", lastRawResponse);
            throw new Exception("Failed to extract RFQ data: " + e.getMessage(), e);
        }
    }

    /**
     * Builds the prompt for LLaMA - strict JSON-only output
     */
    private String buildPrompt(String extractedText) {
        // Limit text to avoid context overflow
        String truncatedText = extractedText.length() > 8000 
                ? extractedText.substring(0, 8000) + "...[truncated]" 
                : extractedText;
        
        return """
            You are a procurement data extraction agent. Your task is to extract supplier quotation data from the text below.

            CRITICAL RULES:
            1. Output ONLY valid JSON - no markdown, no code fences, no explanations
            2. If a field cannot be found, use null or empty string - do NOT hallucinate values
            3. Prices should be numbers (not strings)
            4. Dates should be in YYYY-MM-DD format
            5. Calculate total_price as quantity * unit_price if not explicitly stated

            Required JSON structure:
            {
              "supplier_name": "string (required)",
              "rfq_number": "string or null",
              "quotation_date": "YYYY-MM-DD or null",
              "currency": "string (EGP, USD, EUR, etc.)",
              "items": [
                {
                  "product_name": "string (required)",
                  "quantity": number (required, must be > 0),
                  "unit_price": number (required, must be > 0),
                  "total_price": number
                }
              ],
              "subtotal": number or null,
              "tax": number or null,
              "grand_total": number (required, must be > 0),
              "delivery_lead_time_days": number or null
            }

            TEXT TO EXTRACT FROM:
            ---
            %s
            ---

            JSON OUTPUT:""".formatted(truncatedText);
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

        logger.debug("Calling LLaMA API at: {} with model: {}", llamaApiUrl, llamaModel);

        try {
            // For Ollama API (local LLaMA) - use full URI directly, not baseUrl
            Mono<Map> response = webClient.post()
                    .uri(llamaApiUrl)  // Full URL since we didn't set baseUrl
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(requestBody)
                    .retrieve()
                    .onStatus(status -> status.is4xxClientError() || status.is5xxServerError(),
                            clientResponse -> clientResponse.bodyToMono(String.class)
                                    .map(body -> new RuntimeException("LLaMA API error: " + clientResponse.statusCode() + " - " + body)))
                    .bodyToMono(Map.class)
                    .timeout(Duration.ofSeconds(TIMEOUT_SECONDS));

            Map<String, Object> result = response.block();
            
            if (result == null) {
                throw new Exception("LLaMA API returned null response - is Ollama running?");
            }

            // Extract response text from Ollama format
            String responseText = (String) result.get("response");
            if (responseText == null || responseText.trim().isEmpty()) {
                // Check for error in response
                if (result.containsKey("error")) {
                    throw new Exception("LLaMA API error: " + result.get("error"));
                }
                throw new Exception("LLaMA API returned empty response");
            }

            logger.info("LLaMA API call successful, response length: {} chars", responseText.length());
            return responseText.trim();
            
        } catch (java.util.concurrent.TimeoutException e) {
            logger.error("LLaMA API timeout after {} seconds", TIMEOUT_SECONDS);
            throw new RuntimeException("LLaMA API timeout - the model is taking too long to respond. Try with a shorter PDF.", e);
        } catch (Exception e) {
            logger.error("Error calling LLaMA API: {}", e.getMessage());
            
            String errorMsg = e.getMessage() != null ? e.getMessage() : "";
            
            // Handle specific error cases with helpful messages
            if (errorMsg.contains("Connection refused")) {
                throw new RuntimeException("Cannot connect to LLaMA/Ollama. Please ensure Ollama is running: 'ollama serve'", e);
            }
            if (errorMsg.contains("more system memory") || errorMsg.contains("memory")) {
                throw new RuntimeException(
                    "الذاكرة غير كافية - Insufficient memory for AI model. " +
                    "Try: 1) Close other applications, 2) Use smaller model: 'ollama pull tinyllama' then set LLAMA_MODEL=tinyllama, " +
                    "3) Or manually enter the PDF data.", e);
            }
            if (errorMsg.contains("model") && errorMsg.contains("not found")) {
                throw new RuntimeException(
                    "AI model not found. Please pull the model first: 'ollama pull " + llamaModel + "'", e);
            }
            
            throw new RuntimeException("Failed to call LLaMA API: " + errorMsg, e);
        }
    }

    /**
     * Parses JSON response from LLaMA with repair attempts
     */
    private ExtractedRFQDTO parseJSONResponse(String jsonResponse) throws Exception {
        try {
            // Step 1: Clean JSON response
            String cleanedJson = repairJson(jsonResponse);
            logger.debug("Cleaned JSON (first 500 chars): {}", 
                    cleanedJson.substring(0, Math.min(500, cleanedJson.length())));

            // Step 2: Parse JSON
            Map<String, Object> jsonMap;
            try {
                jsonMap = objectMapper.readValue(cleanedJson, Map.class);
            } catch (Exception parseError) {
                logger.warn("First parse attempt failed, trying additional repairs: {}", parseError.getMessage());
                // Try extracting JSON object from response
                cleanedJson = extractJsonObject(cleanedJson);
                jsonMap = objectMapper.readValue(cleanedJson, Map.class);
            }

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
            logger.error("Error parsing JSON response from LLaMA: {}", e.getMessage());
            logger.debug("Raw response that failed to parse: {}", jsonResponse);
            throw new Exception("تعذر استخراج البيانات من الملف - Failed to parse AI response: " + e.getMessage(), e);
        }
    }
    
    /**
     * Repairs common JSON issues from LLaMA output
     */
    private String repairJson(String jsonResponse) {
        String cleaned = jsonResponse.trim();
        
        // Remove markdown code blocks
        if (cleaned.startsWith("```json")) {
            cleaned = cleaned.substring(7);
        } else if (cleaned.startsWith("```")) {
            cleaned = cleaned.substring(3);
        }
        if (cleaned.endsWith("```")) {
            cleaned = cleaned.substring(0, cleaned.length() - 3);
        }
        
        // Remove any leading/trailing non-JSON characters
        cleaned = cleaned.trim();
        
        // Fix trailing commas before } or ]
        cleaned = cleaned.replaceAll(",\\s*}", "}");
        cleaned = cleaned.replaceAll(",\\s*]", "]");
        
        // Fix single quotes to double quotes (common LLM mistake)
        // Only if no double quotes exist (to avoid breaking valid JSON)
        if (!cleaned.contains("\"") && cleaned.contains("'")) {
            cleaned = cleaned.replace("'", "\"");
        }
        
        return cleaned.trim();
        }
    
    /**
     * Extracts a JSON object from text that might have extra content
     */
    private String extractJsonObject(String text) {
        // Find the first { and last } 
        int start = text.indexOf('{');
        int end = text.lastIndexOf('}');
        
        if (start >= 0 && end > start) {
            return text.substring(start, end + 1);
        }
        
        // Try to find JSON array
        start = text.indexOf('[');
        end = text.lastIndexOf(']');
        
        if (start >= 0 && end > start) {
            // Wrap in object if it's an array
            return "{\"items\":" + text.substring(start, end + 1) + "}";
        }
        
        return text;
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
     * Normalizes partially extracted data to keep the flow usable for manual confirmation.
     */
    private void normalizeExtractedData(ExtractedRFQDTO data) {
        if (data.getSupplierName() == null || data.getSupplierName().trim().isEmpty() ||
                "string (required)".equalsIgnoreCase(data.getSupplierName().trim())) {
            data.setSupplierName("Unknown Supplier");
        }

        if (data.getItems() == null) {
            data.setItems(new ArrayList<>());
            return;
        }

        for (ExtractedRFQItemDTO item : data.getItems()) {
            if (item.getProductName() == null || item.getProductName().trim().isEmpty() ||
                    "string (required)".equalsIgnoreCase(item.getProductName().trim())) {
                item.setProductName("Unknown Product");
            }

            if (item.getQuantity() == null || item.getQuantity() <= 0) {
                item.setQuantity(1);
            }

            if (item.getUnitPrice() == null || item.getUnitPrice().compareTo(BigDecimal.ZERO) < 0) {
                item.setUnitPrice(BigDecimal.ZERO);
            }

            if (item.getTotalPrice() == null || item.getTotalPrice().compareTo(BigDecimal.ZERO) < 0) {
                item.setTotalPrice(item.getUnitPrice().multiply(BigDecimal.valueOf(item.getQuantity())));
            }
        }

        BigDecimal subtotal = data.getItems().stream()
                .map(ExtractedRFQItemDTO::getTotalPrice)
                .filter(value -> value != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (data.getSubtotal() == null || data.getSubtotal().compareTo(BigDecimal.ZERO) < 0) {
            data.setSubtotal(subtotal);
        }

        BigDecimal tax = data.getTax() == null || data.getTax().compareTo(BigDecimal.ZERO) < 0
                ? BigDecimal.ZERO : data.getTax();
        if (data.getTax() == null) {
            data.setTax(BigDecimal.ZERO);
        }

        if (data.getGrandTotal() == null || data.getGrandTotal().compareTo(BigDecimal.ZERO) <= 0) {
            data.setGrandTotal(data.getSubtotal().add(tax));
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
        
        // Validate items
        for (ExtractedRFQItemDTO item : data.getItems()) {
            if (item.getProductName() == null || item.getProductName().trim().isEmpty()) {
                throw new Exception("Product name is required for all items");
            }
        }
    }
}

