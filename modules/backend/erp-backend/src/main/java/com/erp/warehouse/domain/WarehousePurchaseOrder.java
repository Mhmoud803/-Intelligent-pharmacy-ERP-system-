package com.erp.warehouse.domain;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "warehouse_purchase_order")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class WarehousePurchaseOrder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "warehouse_id", nullable = false)
    private Long warehouseId;

    @Column(name = "product_id", nullable = false)
    private Integer productId;

    @Column(name = "supplier_id")
    private Integer supplierId;

    @Column(name = "requested_qty", nullable = false)
    private Integer requestedQty;

    @Column(name = "status", columnDefinition = "generic_status_t")
    private String status = "OPEN";

    @Column(name = "requested_date")
    private LocalDate requestedDate;

    @Column(name = "created_at", insertable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "rejection_reason")
    private String rejectionReason;

    @Column(name = "received_date")
    private LocalDateTime receivedDate;
}
