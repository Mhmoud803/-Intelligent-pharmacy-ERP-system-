package com.erp.inventory.repository;

import com.erp.inventory.entity.Batch;
import com.erp.inventory.enums.StockType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface BatchRepository extends JpaRepository<Batch, Integer>, JpaSpecificationExecutor<Batch> {

    List<Batch> findByProductId(Integer productId);

    long countByProductId(Integer productId);

    List<Batch> findByLocationId(Integer locationId);

    List<Batch> findByStockType(StockType stockType);

    List<Batch> findByBatchNumberContainingIgnoreCase(String batchNumber);

    List<Batch> findByExpiryDateBefore(LocalDate date);

    long countByExpiryDateBetween(LocalDate from, LocalDate to);

    List<Batch> findByExpiryDateBetween(LocalDate from, LocalDate to);

    @Query("SELECT COALESCE(SUM(b.quantity * COALESCE(b.cost, 0)), 0L) FROM Batch b")
    long totalInventoryValue();

    /** FEFO: available batches for product/location ordered by expiry (first expire first out). */
    @Query("SELECT b FROM Batch b WHERE b.product.id = :productId AND b.location.id = :locationId AND b.expiryDate >= :afterDate AND b.stockType <> com.erp.inventory.enums.StockType.EXPIRED ORDER BY b.expiryDate ASC")
    List<Batch> findAvailableByProductAndLocationOrderByExpiryAsc(
            @Param("productId") Integer productId,
            @Param("locationId") Integer locationId,
            @Param("afterDate") LocalDate afterDate);
}
