package com.erp.odoo.service;

import com.erp.inventory.entity.Product;
import com.erp.inventory.repository.ProductRepository;
import com.erp.odoo.client.OdooClientService;
import com.erp.odoo.exception.OdooRpcException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Maps local catalog rows to Odoo {@code product.product} records (typically by barcode).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OdooProductSyncService {

    private static final String MODEL_PRODUCT = "product.product";

    private final OdooClientService odooClient;
    private final ProductRepository productRepository;

    /**
     * Fetches sellable products from Odoo and links unmapped local products by barcode.
     *
     * @return number of local products updated with an Odoo id
     */
    @Transactional
    public int syncUnmappedProductsFromOdoo() {
        List<OdooProductSnapshot> odooProducts = fetchOdooProducts();
        List<Product> unmappedLocal = productRepository.findByOdooProductIdIsNull();

        Map<String, Integer> odooIdByBarcode = new HashMap<>();
        for (OdooProductSnapshot odooProduct : odooProducts) {
            if (odooProduct.barcode() != null && !odooProduct.barcode().isBlank()) {
                odooIdByBarcode.put(odooProduct.barcode(), odooProduct.id());
            }
        }

        List<Product> toUpdate = new ArrayList<>();
        for (Product local : unmappedLocal) {
            if (local.getBarcode() == null || local.getBarcode().isBlank()) {
                continue;
            }
            Integer odooId = odooIdByBarcode.get(local.getBarcode());
            if (odooId != null) {
                local.setOdooProductId(odooId);
                toUpdate.add(local);
            }
        }

        if (!toUpdate.isEmpty()) {
            productRepository.saveAll(toUpdate);
            log.info("Linked {} local product(s) to Odoo", toUpdate.size());
        }
        return toUpdate.size();
    }

    @SuppressWarnings("unchecked")
    List<OdooProductSnapshot> fetchOdooProducts() {
        Object raw = odooClient.executeCommand(
                MODEL_PRODUCT,
                "search_read",
                List.of(Collections.emptyList(), List.of("id", "barcode")),
                Map.of("limit", 5000));

        if (!(raw instanceof List<?> rows)) {
            throw new OdooRpcException("Unexpected Odoo search_read response type: "
                    + (raw != null ? raw.getClass().getName() : "null"));
        }

        List<OdooProductSnapshot> snapshots = new ArrayList<>();
        for (Object row : rows) {
            if (row instanceof Map<?, ?> map) {
                snapshots.add(new OdooProductSnapshot(
                        toInt(map.get("id")),
                        Objects.toString(map.get("barcode"), null)));
            }
        }
        return snapshots;
    }

    private static int toInt(Object value) {
        if (value instanceof Number number) {
            return number.intValue();
        }
        throw new OdooRpcException("Odoo product id is not numeric: " + value);
    }

    record OdooProductSnapshot(int id, String barcode) {
    }
}
