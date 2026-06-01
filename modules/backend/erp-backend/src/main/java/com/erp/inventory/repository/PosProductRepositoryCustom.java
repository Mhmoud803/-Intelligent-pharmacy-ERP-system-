package com.erp.inventory.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Optional;

public interface PosProductRepositoryCustom {

    Optional<PosProductStockProjection> findInStockByBarcode(String barcode, java.util.UUID locationId);

    Page<PosProductStockProjection> searchInStockByName(String namePattern, java.util.UUID locationId, Pageable pageable);

    Page<PosProductStockProjection> findRecentlySoldInStock(java.util.UUID locationId, Pageable pageable);

    Page<PosProductStockProjection> findAllInStock(java.util.UUID locationId, Pageable pageable);
}
