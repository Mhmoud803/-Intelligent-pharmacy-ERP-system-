package com.erp.purchases.entity;

import com.erp.purchases.enums.WarehouseRequestStatus;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Entity
@Table(name = "warehouse_purchase_order")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class WarehouseRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "warehouse_id")
    private Long warehouseId;

    @Column(name = "supplier_id")
    private Integer supplierId;

    @Column(name = "product_id")
    private Integer productId;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", columnDefinition = "generic_status_t")
    private WarehouseRequestStatus status = WarehouseRequestStatus.OPEN;

    @Column(name = "requested_qty")
    private Integer requestedQty;

    @Column(name = "requested_date")
    private LocalDate requestedDate;
}

