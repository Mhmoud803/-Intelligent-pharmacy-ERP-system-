package com.erp.warehouse.domain;

import com.erp.shared.entity.User;
import com.erp.warehouse.enums.InspectionStatus;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Quality inspection record tied to a goods receipt.
 * ON DELETE CASCADE from goods_receipt.
 */
@Entity
@Table(name = "inspection_record", indexes = {
        @Index(name = "idx_ir_goods_receipt", columnList = "goods_receipt_id"),
        @Index(name = "idx_ir_status", columnList = "status")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
public class InspectionRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "goods_receipt_id", nullable = false)
    private GoodsReceipt goodsReceipt;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private InspectionStatus status = InspectionStatus.PENDING;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "inspected_by_user_id")
    private User inspectedBy;

    @Column(name = "inspected_at")
    private LocalDateTime inspectedAt;

    @Column(name = "notes", columnDefinition = "TEXT")
    private String notes;
}
