package com.erp.warehouse.repo;

import com.erp.warehouse.domain.ReorderLevel;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ReorderLevelRepository extends JpaRepository<ReorderLevel, Long> {

    Optional<ReorderLevel> findByProductId(Integer productId);

    boolean existsByProductId(Integer productId);
}
