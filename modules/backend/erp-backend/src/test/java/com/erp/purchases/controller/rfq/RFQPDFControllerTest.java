package com.erp.purchases.controller.rfq;

import com.erp.purchases.dto.rfq.ExtractedRFQDTO;
import com.erp.purchases.dto.rfq.ExtractedRFQItemDTO;
import com.erp.purchases.entity.RFQQuotation;
import com.erp.purchases.service.rfq.RFQPDFService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockMultipartFile;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Pure Mockito unit tests for {@link RFQPDFController}.
 * The PDF extraction service (and the Ollama LLM behind it) is fully mocked.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("RFQPDFController — pure unit test")
class RFQPDFControllerTest {

    @Mock private RFQPDFService rfqPDFService;
    private RFQPDFController controller;

    @BeforeEach
    void setUp() {
        controller = new RFQPDFController(rfqPDFService);
    }

    // ------------------------------------------------ uploadPDF

    @Test
    @DisplayName("POST /{rfqId}/upload-pdf with empty file → 400 with Arabic message")
    void uploadPdf_emptyFile_returns400() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "empty.pdf", "application/pdf", new byte[0]);

        ResponseEntity<?> response = controller.uploadPDF(1L, file);

        assertThat(response.getStatusCode().value()).isEqualTo(400);
        assertThat(((Map<?, ?>) response.getBody()).get("error").toString())
                .contains("الملف فارغ");
        verifyNoInteractions(rfqPDFService);
    }

    @Test
    @DisplayName("POST /{rfqId}/upload-pdf with .jpg extension → 400 invalid type")
    void uploadPdf_nonPdf_returns400() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "invoice.jpg", "image/jpeg", new byte[]{1, 2, 3});

        ResponseEntity<?> response = controller.uploadPDF(1L, file);

        assertThat(response.getStatusCode().value()).isEqualTo(400);
        assertThat(((Map<?, ?>) response.getBody()).get("error").toString())
                .contains("نوع الملف غير صالح");
        verifyNoInteractions(rfqPDFService);
    }

    @Test
    @DisplayName("POST /{rfqId}/upload-pdf >10MB → 400 size exceeded")
    void uploadPdf_oversize_returns400() {
        byte[] bigPayload = new byte[11 * 1024 * 1024];
        MockMultipartFile file = new MockMultipartFile(
                "file", "huge.pdf", "application/pdf", bigPayload);

        ResponseEntity<?> response = controller.uploadPDF(1L, file);

        assertThat(response.getStatusCode().value()).isEqualTo(400);
        assertThat(((Map<?, ?>) response.getBody()).get("error").toString())
                .contains("حجم الملف كبير جداً");
        verifyNoInteractions(rfqPDFService);
    }

    @Test
    @DisplayName("POST /{rfqId}/upload-pdf happy path → 200 with extracted DTO")
    void uploadPdf_happyPath_returns200() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file", "quote.pdf", "application/pdf", "PDF".getBytes());
        ExtractedRFQDTO payload = new ExtractedRFQDTO();
        payload.setSupplierName("Acme");
        when(rfqPDFService.extractFromPDF(eq(1L), any())).thenReturn(payload);

        ResponseEntity<?> response = controller.uploadPDF(1L, file);

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getBody()).isSameAs(payload);
        verify(rfqPDFService).extractFromPDF(eq(1L), any());
    }

    @Test
    @DisplayName("POST /{rfqId}/upload-pdf with IllegalStateException → 409 conflict")
    void uploadPdf_concurrentConflict_returns409() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file", "quote.pdf", "application/pdf", "PDF".getBytes());
        when(rfqPDFService.extractFromPDF(eq(1L), any()))
                .thenThrow(new IllegalStateException("already processing"));

        ResponseEntity<?> response = controller.uploadPDF(1L, file);

        assertThat(response.getStatusCode().value()).isEqualTo(409);
        assertThat(((Map<?, ?>) response.getBody()).get("error").toString())
                .contains("already processing");
    }

    @Test
    @DisplayName("POST /{rfqId}/upload-pdf with Ollama connection refused → 500 with Arabic hint")
    void uploadPdf_ollamaDown_returns500() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file", "quote.pdf", "application/pdf", "PDF".getBytes());
        when(rfqPDFService.extractFromPDF(eq(1L), any()))
                .thenThrow(new RuntimeException("Connection refused"));

        ResponseEntity<?> response = controller.uploadPDF(1L, file);

        assertThat(response.getStatusCode().value()).isEqualTo(500);
        assertThat(((Map<?, ?>) response.getBody()).get("error").toString())
                .contains("خدمة الذكاء الاصطناعي غير متاحة");
    }

    // ------------------------------------------------ confirmExtraction

    @Test
    @DisplayName("POST /{rfqId}/confirm-extraction happy path → 200 saved quotation")
    void confirm_happyPath_returns200() {
        ExtractedRFQDTO dto = new ExtractedRFQDTO();
        dto.setSupplierName("Acme");
        ExtractedRFQItemDTO item = new ExtractedRFQItemDTO();
        dto.setItems(List.of(item));

        RFQQuotation saved = new RFQQuotation();
        saved.setQuotationId(99L);
        when(rfqPDFService.confirmAndSave(eq(1L), any(ExtractedRFQDTO.class))).thenReturn(saved);

        ResponseEntity<?> response = controller.confirmExtraction(1L, dto);

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getBody()).isSameAs(saved);
    }

    @Test
    @DisplayName("POST /{rfqId}/confirm-extraction with null body → 400 Arabic error")
    void confirm_nullBody_returns400() {
        ResponseEntity<?> response = controller.confirmExtraction(1L, null);

        assertThat(response.getStatusCode().value()).isEqualTo(400);
        assertThat(((Map<?, ?>) response.getBody()).get("error").toString())
                .contains("لا توجد بيانات للحفظ");
        verifyNoInteractions(rfqPDFService);
    }

    @Test
    @DisplayName("POST /{rfqId}/confirm-extraction missing supplier name → 400")
    void confirm_missingSupplierName_returns400() {
        ExtractedRFQDTO dto = new ExtractedRFQDTO();
        dto.setSupplierName("   ");
        dto.setItems(List.of(new ExtractedRFQItemDTO()));

        ResponseEntity<?> response = controller.confirmExtraction(1L, dto);

        assertThat(response.getStatusCode().value()).isEqualTo(400);
        assertThat(((Map<?, ?>) response.getBody()).get("error").toString())
                .contains("اسم المورد مطلوب");
        verifyNoInteractions(rfqPDFService);
    }

    @Test
    @DisplayName("POST /{rfqId}/confirm-extraction empty items → 400")
    void confirm_emptyItems_returns400() {
        ExtractedRFQDTO dto = new ExtractedRFQDTO();
        dto.setSupplierName("Acme");
        dto.setItems(List.of());

        ResponseEntity<?> response = controller.confirmExtraction(1L, dto);

        assertThat(response.getStatusCode().value()).isEqualTo(400);
        assertThat(((Map<?, ?>) response.getBody()).get("error").toString())
                .contains("يجب إضافة صنف واحد على الأقل");
        verifyNoInteractions(rfqPDFService);
    }
}
