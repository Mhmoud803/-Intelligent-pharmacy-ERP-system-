package com.erp.inventory.repository;

import com.erp.inventory.entity.ProductAdditionRequest;
import com.erp.inventory.entity.ProductAdditionRequestStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface ProductAdditionRequestRepository extends JpaRepository<ProductAdditionRequest, Long> {
    List<ProductAdditionRequest> findByCurrentAssignedLocationId(UUID currentAssignedLocationId);
    List<ProductAdditionRequest> findByStatus(ProductAdditionRequestStatus status);
}
