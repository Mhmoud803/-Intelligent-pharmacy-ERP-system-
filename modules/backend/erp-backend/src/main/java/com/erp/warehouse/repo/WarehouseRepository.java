package com.erp.warehouse.repo;

import com.erp.warehouse.domain.Warehouse;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface WarehouseRepository extends JpaRepository<Warehouse, Long> {

    Optional<Warehouse> findByName(String name);

    boolean existsByName(String name);

    Optional<Warehouse> findByIsMainWarehouseTrue();

    Optional<Warehouse> findByLocationId(Integer locationId);
}
