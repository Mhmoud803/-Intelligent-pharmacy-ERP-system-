package com.erp.repository;

import com.erp.entity.SupplierProduct;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SupplierProductRepository extends JpaRepository<SupplierProduct, Long> {
    Optional<SupplierProduct> findBySupplierIdAndProductId(Integer supplierId, Integer productId);
    List<SupplierProduct> findByProductId(Integer productId);
}



