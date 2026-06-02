package com.erp.warehouse.repo;

import com.erp.warehouse.domain.Warehouse;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface WarehouseRepository extends JpaRepository<Warehouse, Long> {

    Optional<Warehouse> findByName(String name);

    boolean existsByName(String name);

    Optional<Warehouse> findByIsMainWarehouseTrue();

    Optional<Warehouse> findByLocationId(UUID locationId);

    @org.springframework.data.jpa.repository.Query("SELECT new com.erp.common.dto.LookupDto(CAST(w.id AS integer), w.name) FROM Warehouse w ORDER BY w.name ASC")
    java.util.List<com.erp.common.dto.LookupDto> findAllLookups();

    /**
     * Returns all sub-warehouses (excludes the Main Warehouse by its hardcoded UUID and isMainWarehouse flag).
     */
    @Query("SELECT w FROM Warehouse w WHERE (w.isMainWarehouse IS NULL OR w.isMainWarehouse = false) " +
           "AND (w.locationId IS NULL OR w.locationId != :mainWarehouseId)")
    java.util.List<Warehouse> findSubWarehouses(@org.springframework.data.repository.query.Param("mainWarehouseId") java.util.UUID mainWarehouseId);
}
