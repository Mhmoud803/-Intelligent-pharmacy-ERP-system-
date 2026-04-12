package com.erp.purchases.entity;

import com.erp.purchases.enums.WarehouseRequestStatus;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Entity
@Table(name = "replenishment_request")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class WarehouseRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "rep_id")
    private Long id;

    @Column(name = "req_loc_id")
    private Integer locationId;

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

