package com.erp.inventory.repository;

import com.erp.inventory.entity.Batch;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BatchRepository extends JpaRepository<Batch, UUID>, JpaSpecificationExecutor<Batch> {

    List<Batch> findByProductId(UUID productId);

    long countByProductId(UUID productId);

    List<Batch> findByBatchNumberContainingIgnoreCase(String batchNumber);

    List<Batch> findByExpiryDateBefore(LocalDate date);

    long countByExpiryDateBetween(LocalDate from, LocalDate to);

    List<Batch> findByExpiryDateBetween(LocalDate from, LocalDate to);

    // totalInventoryValue() should probably be calculated from PharmacyInventory and StockLevels, 
    // but for now we remove it since Batch no longer has quantity
    @Query("SELECT b FROM Batch b WHERE b.location.id = :locationId AND b.quantity > 0")
    List<Batch> findByLocationIdAndQuantityGreaterThanZero(@Param("locationId") UUID locationId);

    @Query("SELECT COALESCE(SUM(b.quantity), 0) FROM Batch b WHERE b.location.id = :locationId AND b.product.id = :productId AND b.expiryDate >= CURRENT_DATE")
    Integer calculateTotalValidQuantity(@Param("locationId") UUID locationId, @Param("productId") UUID productId);

    @Query("SELECT b FROM Batch b WHERE b.parentBatch.id = :parentBatchId AND b.location.id = :locationId")
    Optional<Batch> findByParentBatchIdAndLocationId(@Param("parentBatchId") UUID parentBatchId, @Param("locationId") UUID locationId);

    List<Batch> findByProductIdAndLocationIdAndQuantityGreaterThanOrderByExpiryDateAsc(UUID productId, UUID locationId, Integer quantity);
}
