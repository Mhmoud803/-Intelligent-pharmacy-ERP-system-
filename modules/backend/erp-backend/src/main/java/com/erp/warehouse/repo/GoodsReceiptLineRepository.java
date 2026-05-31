package com.erp.warehouse.repo;

import com.erp.warehouse.domain.GoodsReceiptLine;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface GoodsReceiptLineRepository extends JpaRepository<GoodsReceiptLine, Long> {

    List<GoodsReceiptLine> findByGoodsReceiptId(Long goodsReceiptId);

    List<GoodsReceiptLine> findByProductId(java.util.UUID productId);
}
