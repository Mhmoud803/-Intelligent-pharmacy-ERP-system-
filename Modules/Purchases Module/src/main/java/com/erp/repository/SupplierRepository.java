package com.erp.repository;

import com.erp.entity.Supplier;
import com.erp.entity.SupplierStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Repository
public interface SupplierRepository extends JpaRepository<Supplier, Long> {

    Optional<Supplier> findBySupplierEmail(String email);

    boolean existsBySupplierEmail(String email);

    @Query("SELECT s FROM Supplier s WHERE " +
            "(:name IS NULL OR LOWER(s.supplierName) LIKE LOWER(CONCAT('%', :name, '%'))) AND " +
            "(:phone IS NULL OR s.supplierPhone LIKE CONCAT('%', :phone, '%'))")
    List<Supplier> searchSuppliers(@Param("name") String name, @Param("phone") String phone);

    List<Supplier> findByActiveStatus(SupplierStatus status);

    @Modifying
    @Transactional
    @Query(value = "UPDATE Supplier SET active_status = 'ACTIVE' WHERE CAST(active_status AS text) = 'active'", nativeQuery = true)
    void fixEnumData();
}
