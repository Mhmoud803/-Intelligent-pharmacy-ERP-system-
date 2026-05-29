package com.erp.inventory.repository;

import com.erp.inventory.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Integer>, JpaSpecificationExecutor<Product> {

    Optional<Product> findFirstByNameIgnoreCase(String name);

    List<Product> findByOdooProductIdIsNull();

    @org.springframework.data.jpa.repository.Query("SELECT new com.erp.common.dto.LookupDto(p.id, p.name) FROM InventoryProduct p ORDER BY p.name ASC")
    List<com.erp.common.dto.LookupDto> findAllLookups();
}



