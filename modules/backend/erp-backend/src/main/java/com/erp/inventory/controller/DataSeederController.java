package com.erp.inventory.controller;

import com.erp.inventory.service.DataSeederService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@RestController
@RequestMapping("/api/inventory/seeder")
@CrossOrigin(origins = "*")
@RequiredArgsConstructor
public class DataSeederController {

    private final DataSeederService dataSeederService;

    @PostMapping("/upload")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<String> uploadCsv(@RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) {
            return ResponseEntity.badRequest().body("Please select a CSV file to upload.");
        }
        
        try {
            dataSeederService.seedProductsFromCsv(file);
            return ResponseEntity.ok("Successfully seeded products from CSV.");
        } catch (IOException e) {
            return ResponseEntity.internalServerError().body("Failed to process the uploaded CSV file.");
        }
    }
}
