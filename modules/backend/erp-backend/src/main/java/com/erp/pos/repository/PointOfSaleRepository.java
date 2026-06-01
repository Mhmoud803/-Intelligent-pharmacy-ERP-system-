package com.erp.pos.repository;

import com.erp.pos.entity.PointOfSale;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface PointOfSaleRepository extends JpaRepository<PointOfSale, UUID> {
    List<PointOfSale> findByLocationId(UUID locationId);
}
