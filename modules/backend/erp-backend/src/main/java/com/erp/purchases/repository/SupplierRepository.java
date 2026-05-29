package com.erp.purchases.repository;

import com.erp.shared.entity.Supplier;
import com.erp.shared.enums.SupplierStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SupplierRepository extends JpaRepository<Supplier, Long> {
    
    Optional<Supplier> findBySupplierEmail(String email);
    
    boolean existsBySupplierEmail(String email);
    
    // CAST(... AS string) forces PostgreSQL to bind nullable string params as
    // varchar rather than bytea, which otherwise breaks LIKE/LOWER with nulls.
    @Query("SELECT s FROM Supplier s WHERE " +
           "(CAST(:name AS string) IS NULL OR LOWER(s.supplierName) LIKE LOWER(CONCAT('%', CAST(:name AS string), '%'))) AND " +
           "(CAST(:phone AS string) IS NULL OR s.supplierPhone LIKE CONCAT('%', CAST(:phone AS string), '%'))")
    List<Supplier> searchSuppliers(@Param("name") String name, @Param("phone") String phone);
    
    List<Supplier> findByActiveStatus(SupplierStatus status);
    
    /**
     * Find supplier by exact name match (case-insensitive)
     */
    @Query("SELECT s FROM Supplier s WHERE LOWER(s.supplierName) = LOWER(:name)")
    Optional<Supplier> findBySupplierNameIgnoreCase(@Param("name") String name);
    
    /**
     * Find suppliers whose name contains the search term (case-insensitive)
     */
    @Query("SELECT s FROM Supplier s WHERE LOWER(s.supplierName) LIKE LOWER(CONCAT('%', :name, '%'))")
    List<Supplier> findBySupplierNameContainingIgnoreCase(@Param("name") String name);

    List<Supplier> findByOdooSupplierIdIsNull();

    @Query("SELECT new com.erp.common.dto.LookupDto(CAST(s.supplierId AS integer), s.supplierName) FROM Supplier s ORDER BY s.supplierName ASC")
    List<com.erp.common.dto.LookupDto> findAllLookups();
}

