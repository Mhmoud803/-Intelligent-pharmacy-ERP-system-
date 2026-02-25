package com.erp.inventory.repository;

import com.erp.inventory.entity.StockLevelTransaction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StockLevelTransactionRepository extends JpaRepository<StockLevelTransaction, Long> {
    List<StockLevelTransaction> findByStockLevelIdOrderByCreatedAtDesc(Integer stockLevelId);
}
