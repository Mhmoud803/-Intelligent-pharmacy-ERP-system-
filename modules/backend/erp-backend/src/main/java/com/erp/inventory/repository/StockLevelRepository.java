package com.erp.inventory.repository;

import com.erp.inventory.entity.StockLevel;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

import java.util.UUID;

public interface StockLevelRepository extends JpaRepository<StockLevel, UUID> {

    List<StockLevel> findByProductId(UUID productId);

    List<StockLevel> findByLocationIdAndProductId(UUID locationId, UUID productId);

    List<StockLevel> findByLocationId(UUID locationId);

    Optional<StockLevel> findByProductIdAndLocationId(UUID productId, UUID locationId);

    Optional<StockLevel> findByProductIdAndLocationIdAndStockType(UUID productId, UUID locationId, String stockType);

    @org.springframework.data.jpa.repository.Query("SELECT COALESCE(sl.onHandQuantity, 0) FROM StockLevel sl WHERE sl.product.id = :productId AND sl.location.id = :inventoryId AND sl.stockType = 'AVAILABLE'")
    Integer getBranchAvailableStock(@org.springframework.data.repository.query.Param("productId") UUID productId, @org.springframework.data.repository.query.Param("inventoryId") UUID inventoryId);
}
