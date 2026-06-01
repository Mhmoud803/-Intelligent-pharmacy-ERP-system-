package com.erp.inventory.service;

import com.erp.inventory.dto.PosProductResponseDTO;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface PosProductService {

    /**
     * POS product lookup: exact barcode, name search, or recently sold / in-stock browse.
     */
    Page<PosProductResponseDTO> searchProducts(String query, java.util.UUID locationId, Pageable pageable);
}
