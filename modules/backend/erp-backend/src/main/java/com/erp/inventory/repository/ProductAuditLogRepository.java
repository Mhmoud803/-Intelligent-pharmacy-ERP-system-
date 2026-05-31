package com.erp.inventory.repository;

import com.erp.inventory.entity.ProductAuditLog;
import org.springframework.data.jpa.repository.JpaRepository;

import org.springframework.data.domain.Pageable;

import java.util.List;

public interface ProductAuditLogRepository extends JpaRepository<ProductAuditLog, Long> {
    List<ProductAuditLog> findByProductIdOrderByCreatedAtDesc(java.util.UUID productId, Pageable pageable);
}
