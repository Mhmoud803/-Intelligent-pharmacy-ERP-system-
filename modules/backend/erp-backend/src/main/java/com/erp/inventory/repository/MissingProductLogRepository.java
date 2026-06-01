package com.erp.inventory.repository;

import com.erp.inventory.entity.MissingProductLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface MissingProductLogRepository extends JpaRepository<MissingProductLog, Integer> {
    List<MissingProductLog> findByLocationIdAndStatusOrderByCreatedAtDesc(java.util.UUID locationId, String status);
}
