package com.erp.inventory.repository;

import com.erp.inventory.entity.AtcCode;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface AtcCodeRepository extends JpaRepository<AtcCode, Integer> {
    
    @Query("SELECT a FROM AtcCode a WHERE LOWER(a.code) LIKE LOWER(CONCAT('%', :query, '%')) OR LOWER(a.name) LIKE LOWER(CONCAT('%', :query, '%'))")
    Page<AtcCode> searchByCodeOrName(@Param("query") String query, Pageable pageable);
}
