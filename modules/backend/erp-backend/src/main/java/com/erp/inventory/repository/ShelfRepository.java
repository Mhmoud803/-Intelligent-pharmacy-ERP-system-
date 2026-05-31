package com.erp.inventory.repository;

import com.erp.inventory.entity.Shelf;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

import java.util.UUID;

public interface ShelfRepository extends JpaRepository<Shelf, Integer> {

    List<Shelf> findByLocationId(UUID locationId);
}
