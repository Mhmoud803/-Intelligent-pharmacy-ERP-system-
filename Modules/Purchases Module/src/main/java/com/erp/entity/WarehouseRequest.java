package com.erp.entity;

import com.erp.enums.WarehouseRequestStatus;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Entity
@Table(name = "ReplishmentRequest")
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
    @Column(name = "status")
    private WarehouseRequestStatus status = WarehouseRequestStatus.PENDING;

    @Column(name = "requested_Qty")
    private Integer requestedQty;

    @Column(name = "requested_date")
    private LocalDate requestedDate;
}

