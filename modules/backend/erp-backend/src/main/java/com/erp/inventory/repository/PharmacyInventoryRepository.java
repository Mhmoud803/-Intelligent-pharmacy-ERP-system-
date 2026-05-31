package com.erp.inventory.repository;

import com.erp.inventory.entity.PharmacyInventory;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface PharmacyInventoryRepository extends JpaRepository<PharmacyInventory, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<PharmacyInventory> findByLocationIdAndBatchId(
            @Param("locationId") UUID locationId, 
            @Param("batchId") UUID batchId
    );

    @org.springframework.data.jpa.repository.Query(
        "SELECT pi FROM PharmacyInventory pi " +
        "JOIN pi.batch b " +
        "WHERE pi.location.id = :locationId " +
        "AND b.product.id = :productId " +
        "AND pi.quantity > 0 " +
        "ORDER BY b.expiryDate ASC"
    )
    java.util.List<PharmacyInventory> findAvailableByProductAndLocationOrderByExpiryAsc(
            @Param("productId") UUID productId,
            @Param("locationId") UUID locationId
    );
}
