package com.erp.warehouse.repo;

import com.erp.warehouse.domain.Warehouse;
import org.springframework.data.jpa.repository.JpaRepository;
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
}
