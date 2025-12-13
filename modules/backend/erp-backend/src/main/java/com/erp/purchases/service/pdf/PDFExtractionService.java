package com.erp.purchases.service.pdf;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

/**
 * Service for extracting text from PDF files
 */
@Service
public class PDFExtractionService {

    private static final Logger logger = LoggerFactory.getLogger(PDFExtractionService.class);
    private static final long MAX_FILE_SIZE = 10 * 1024 * 1024; // 10MB

    /**
     * Extracts text content from a PDF file
     *
     * @param file PDF file to extract text from
     * @return Extracted text content
     * @throws IOException if file cannot be read or is invalid
     * @throws IllegalArgumentException if file is not a PDF or exceeds size limit
     */
    public String extractText(MultipartFile file) throws IOException {
        // Validate file
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("PDF file is required");
        }

        if (!file.getContentType().equals("application/pdf")) {
            throw new IllegalArgumentException("File must be a PDF");
        }

        if (file.getSize() > MAX_FILE_SIZE) {
            throw new IllegalArgumentException("PDF file size exceeds maximum limit of 10MB");
        }

        // Extract text using PDFBox
        PDDocument document = null;
        try {
            document = Loader.loadPDF(file.getBytes());
            
            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setStartPage(1);
            stripper.setEndPage(document.getNumberOfPages());

            String text = stripper.getText(document);
            logger.info("Extracted {} characters from PDF", text.length());

            if (text.trim().isEmpty()) {
                throw new IllegalArgumentException("PDF appears to be empty or contains no extractable text");
            }

            return text;
        } catch (IOException e) {
            logger.error("Error extracting text from PDF", e);
            throw new IOException("Failed to extract text from PDF: " + e.getMessage(), e);
        } finally {
            if (document != null) {
                try {
                    document.close();
                } catch (IOException e) {
                    logger.warn("Error closing PDF document", e);
                }
            }
        }
    }
}

