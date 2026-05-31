package com.erp.inventory.repository;

import com.erp.inventory.entity.BatchTransactionLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BatchTransactionLogRepository extends JpaRepository<BatchTransactionLog, Long> {
    List<BatchTransactionLog> findByBatchIdOrderByCreatedAtDesc(java.util.UUID batchId);
}
