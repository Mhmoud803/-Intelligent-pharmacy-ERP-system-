package com.erp.inventory.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Optional;

public interface PosProductRepositoryCustom {

    Optional<PosProductStockProjection> findInStockByBarcode(String barcode);

    Page<PosProductStockProjection> searchInStockByName(String namePattern, Pageable pageable);

    Page<PosProductStockProjection> findRecentlySoldInStock(Pageable pageable);

    Page<PosProductStockProjection> findAllInStock(Pageable pageable);
}
