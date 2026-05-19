package com.erp.odoo.service;

import com.erp.odoo.client.OdooClientService;
import com.erp.purchases.repository.SupplierRepository;
import com.erp.shared.entity.Supplier;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Service to synchronize local Suppliers with Odoo's res.partner model.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OdooSupplierSyncService {

    private static final String MODEL_RES_PARTNER = "res.partner";

    private final OdooClientService odooClient;
    private final SupplierRepository supplierRepository;

    /**
     * Fetches suppliers from Odoo and maps their ID to our local suppliers
     * by matching the Odoo 'vat' field against our local 'taxId'.
     */
    @Transactional
    public void syncSuppliersFromOdoo() {
        log.info("Starting Odoo supplier synchronization...");

        // 1. Fetch unmapped local suppliers
        List<Supplier> unmappedLocalSuppliers = supplierRepository.findByOdooSupplierIdIsNull();
        if (unmappedLocalSuppliers.isEmpty()) {
            log.info("No unmapped local suppliers found. Sync complete.");
            return;
        }

        // Build a map of clean tax IDs to local suppliers for efficient lookup
        // Assuming unique taxId for unmapped suppliers
        Map<String, Supplier> localSuppliersByTaxId = unmappedLocalSuppliers.stream()
                .filter(s -> s.getTaxId() != null && !s.getTaxId().trim().isEmpty())
                .collect(Collectors.toMap(
                        s -> cleanString(s.getTaxId()),
                        s -> s,
                        (existing, replacement) -> existing // Keep the first if duplicate
                ));

        if (localSuppliersByTaxId.isEmpty()) {
            log.warn("Unmapped local suppliers have no taxId. Cannot match with Odoo.");
            return;
        }

        // 2. Fetch from Odoo res.partner
        // Optimization: Domain to only fetch partners that are suppliers
        List<Object> domain = List.of(List.of("supplier_rank", ">", 0));
        List<Object> fields = List.of("id", "name", "vat");
        
        List<Object> args = List.of(domain, fields);
        Map<String, Object> kwargs = Map.of("limit", 5000);

        Object rawResponse = odooClient.executeCommand(MODEL_RES_PARTNER, "search_read", args, kwargs);

        if (!(rawResponse instanceof List<?>)) {
            log.error("Unexpected response type from Odoo search_read: {}", 
                      (rawResponse != null ? rawResponse.getClass().getName() : "null"));
            return;
        }

        List<?> odooPartners = (List<?>) rawResponse;
        int matchCount = 0;
        List<Supplier> toUpdate = new ArrayList<>();

        // 3. The Mapping Logic
        for (Object row : odooPartners) {
            if (row instanceof Map<?, ?> partnerMap) {
                Object vatObj = partnerMap.get("vat");
                if (vatObj instanceof String) {
                    String vat = (String) vatObj;
                    if (!vat.isBlank()) {
                        String cleanVat = cleanString(vat);

                        Supplier matchedSupplier = localSuppliersByTaxId.get(cleanVat);
                        if (matchedSupplier != null) {
                            Object idObj = partnerMap.get("id");
                            if (idObj instanceof Number) {
                                matchedSupplier.setOdooSupplierId(((Number) idObj).longValue());
                                toUpdate.add(matchedSupplier);
                                
                                // Remove from map to prevent re-matching if duplicates exist in Odoo
                                localSuppliersByTaxId.remove(cleanVat);
                                matchCount++;
                            }
                        }
                    }
                }
            }
        }

        // 4. Batch Save
        if (!toUpdate.isEmpty()) {
            supplierRepository.saveAll(toUpdate);
            log.info("Successfully mapped {} suppliers from Odoo.", matchCount);
        } else {
            log.info("Finished sync. No matches found between local unmapped suppliers and Odoo partners.");
        }
    }

    /**
     * Strips spaces and dashes for a clean, case-insensitive comparison.
     */
    private String cleanString(String input) {
        if (input == null) return "";
        return input.replaceAll("[\\s\\-]", "").toLowerCase();
    }
}
