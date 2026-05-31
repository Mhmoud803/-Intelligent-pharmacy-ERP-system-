package com.erp.inventory.repository;

import com.erp.inventory.entity.BatchShelfAllocation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

import java.util.UUID;

public interface BatchShelfAllocationRepository extends JpaRepository<BatchShelfAllocation, Integer> {

    List<BatchShelfAllocation> findByBatchId(UUID batchId);

    List<BatchShelfAllocation> findByShelfId(Integer shelfId);
}
