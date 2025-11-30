package com.erp.repository;

import com.erp.entity.RFQ;
import com.erp.entity.RFQStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RFQRepository extends JpaRepository<RFQ, Long> {
    
    List<RFQ> findByUserId(Long userId);
    
    List<RFQ> findByStatus(RFQStatus status);
    
    @Query("SELECT r FROM RFQ r WHERE r.supplier.supplierId = :supplierId " +
           "AND r.status IN :statuses")
    List<RFQ> findBySupplierIdAndStatusIn(@Param("supplierId") Long supplierId, 
                                          @Param("statuses") List<RFQStatus> statuses);
}

