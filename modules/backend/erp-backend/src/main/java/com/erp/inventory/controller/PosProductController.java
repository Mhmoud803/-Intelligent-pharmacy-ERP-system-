package com.erp.inventory.controller;

import com.erp.inventory.dto.PosProductResponseDTO;
import com.erp.inventory.service.PosProductService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/inventory/pos-products")
@CrossOrigin(origins = "*")
public class PosProductController {

    private static final int MAX_PAGE_SIZE = 50;

    private final PosProductService posProductService;

    public PosProductController(PosProductService posProductService) {
        this.posProductService = posProductService;
    }

    /**
     * Search products for the POS screen.
     * <ul>
     *   <li>Exact {@code barcode} match → single product (if in stock)</li>
     *   <li>Text {@code query} → case-insensitive name {@code LIKE %query%}</li>
     *   <li>Empty query → recently sold products (paginated), then all in-stock by name</li>
     * </ul>
     * Only products with {@code availableStock &gt; 0} are returned.
     */
    @GetMapping("/search")
    public Page<PosProductResponseDTO> search(
            @RequestParam(value = "query", required = false) String query,
            @RequestParam(value = "locationId", required = false) java.util.UUID locationId,
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "20") int size) {

        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        Pageable pageable = PageRequest.of(Math.max(page, 0), safeSize);
        return posProductService.searchProducts(query, locationId, pageable);
    }
}
