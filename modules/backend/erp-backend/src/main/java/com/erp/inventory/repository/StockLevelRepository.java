package com.erp.inventory.repository;

import com.erp.inventory.entity.StockLevel;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface StockLevelRepository extends JpaRepository<StockLevel, Integer> {

    List<StockLevel> findByProductId(Integer productId);

    List<StockLevel> findByLocationId(Integer locationId);

    Optional<StockLevel> findByProductIdAndLocationId(Integer productId, Integer locationId);

    Optional<StockLevel> findByProductIdAndLocationIdAndStockType(Integer productId, Integer locationId, String stockType);

    @org.springframework.data.jpa.repository.Query("SELECT COALESCE(sl.onHandQuantity, 0) FROM StockLevel sl WHERE sl.product.id = :productId AND sl.location.id = :inventoryId AND sl.stockType = 'AVAILABLE'")
    Integer getBranchAvailableStock(@org.springframework.data.repository.query.Param("productId") Integer productId, @org.springframework.data.repository.query.Param("inventoryId") Integer inventoryId);
}
