package com.erp.warehouse.repo;

import com.erp.warehouse.domain.WarehouseReturn;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface WarehouseReturnRepository extends JpaRepository<WarehouseReturn, Long> {
    List<WarehouseReturn> findByTransferId(Long transferId);
}
