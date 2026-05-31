package com.erp.inventory.repository;

import com.erp.inventory.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PosProductRepository extends JpaRepository<Product, java.util.UUID>, PosProductRepositoryCustom {
}
