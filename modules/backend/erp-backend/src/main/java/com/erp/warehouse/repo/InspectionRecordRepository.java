package com.erp.warehouse.repo;

import com.erp.warehouse.domain.InspectionRecord;
import com.erp.warehouse.enums.InspectionStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface InspectionRecordRepository extends JpaRepository<InspectionRecord, Long> {

    List<InspectionRecord> findByGoodsReceiptId(Long goodsReceiptId);

    List<InspectionRecord> findByStatus(InspectionStatus status);
}
