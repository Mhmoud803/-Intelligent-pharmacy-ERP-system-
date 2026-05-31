package com.erp.warehouse.repo;

import com.erp.warehouse.domain.Movement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface MovementRepository extends JpaRepository<Movement, Long> {

    List<Movement> findByProductId(UUID productId);

    List<Movement> findBySourceWarehouseId(Long warehouseId);

    List<Movement> findByDestinationWarehouseId(Long warehouseId);
}
