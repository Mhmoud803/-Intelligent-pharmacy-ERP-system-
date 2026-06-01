package com.erp.inventory.service.impl;

import com.erp.inventory.entity.Batch;
import com.erp.inventory.entity.Location;
import com.erp.inventory.entity.Product;
import com.erp.inventory.entity.WarehouseStock;
import com.erp.inventory.repository.BatchRepository;
import com.erp.inventory.repository.LocationRepository;
import com.erp.inventory.repository.ProductRepository;
import com.erp.inventory.repository.WarehouseStockRepository;
import com.erp.inventory.service.DataSeederService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

@Slf4j
@Service
@RequiredArgsConstructor
public class CsvDataSeederServiceImpl implements DataSeederService {

    private final ProductRepository productRepository;
    private final BatchRepository batchRepository;
    private final WarehouseStockRepository warehouseStockRepository;
    private final LocationRepository locationRepository;

    private static final UUID MAIN_WAREHOUSE_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");

    @Override
    @Transactional
    public void seedProductsFromCsv(MultipartFile file) {
        Location mainWarehouse = locationRepository.findById(MAIN_WAREHOUSE_ID)
                .orElseThrow(() -> new RuntimeException("Main warehouse not found"));

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            boolean isFirstLine = true;
            
            while ((line = reader.readLine()) != null) {
                if (isFirstLine) {
                    isFirstLine = false;
                    continue; // Skip header
                }
                
                String[] columns = line.split(",", -1);
                if (columns.length < 3) continue;

                String barcode = columns[0].trim();
                String name = columns[1].trim();
                String expiryStr = columns[2].trim();

                // 1. Create Product
                Product product = new Product();
                product.setName(name);
                product.setBarcode(barcode);
                product.setManufacturer("Generic Manufacturer");
                product.setScientificName("Generic Component");
                product.setIsDrug(true);
                
                // Mock pricing
                int cost = ThreadLocalRandom.current().nextInt(20, 201);
                product.setCost(cost);
                product.setSellingPrice((int) (cost * 1.2)); // 20% margin
                
                product = productRepository.save(product);

                // 2. Create Batch
                Batch batch = new Batch();
                batch.setProduct(product);
                batch.setBatchNumber("B-" + ThreadLocalRandom.current().nextInt(1000, 9999));
                batch.setCost(cost);
                batch.setExpiryDate(parseExpiryDate(expiryStr));
                batch.setManufacturingDate(LocalDate.now().minusMonths(6));
                
                batch = batchRepository.save(batch);

                // 3. Inject WarehouseStock
                WarehouseStock stock = new WarehouseStock();
                stock.setLocation(mainWarehouse);
                stock.setBatch(batch);
                stock.setQuantity(50); // Injecting 50 units
                
                warehouseStockRepository.save(stock);
                
                log.info("Seeded Product: {} with Batch: {}", product.getName(), batch.getBatchNumber());
            }
        } catch (Exception e) {
            log.error("Failed to parse CSV file", e);
            throw new RuntimeException("Failed to process CSV file", e);
        }
    }

    private LocalDate parseExpiryDate(String dateStr) {
        if (dateStr == null || dateStr.isBlank() || dateStr.equals("—")) {
            return LocalDate.now().plusYears(1);
        }
        
        // Formats to try
        String[] formats = {"yyyy/MM", "MM/yyyy", "yyyy-MM-dd", "dd/MM/yyyy", "yyyy/MM/dd"};
        
        for (String format : formats) {
            try {
                if (format.length() <= 7) {
                    // For formats without days
                    DateTimeFormatter formatter = DateTimeFormatter.ofPattern(format);
                    YearMonth ym = YearMonth.parse(dateStr, formatter);
                    return ym.atEndOfMonth();
                } else {
                    DateTimeFormatter formatter = DateTimeFormatter.ofPattern(format);
                    return LocalDate.parse(dateStr, formatter);
                }
            } catch (DateTimeParseException ignored) {
            }
        }
        
        log.warn("Could not parse expiry date: '{}', defaulting to 1 year from now", dateStr);
        return LocalDate.now().plusYears(1);
    }
}
