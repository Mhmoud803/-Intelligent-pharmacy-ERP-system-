package com.erp.warehouse.domain;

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
public class InventoryWarehouseRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "rep_id")
    private Long id;

    @Column(name = "product_id")
    private Integer productId;

    @Column(name = "req_loc_id")
    private Integer locationId;

    @Column(name = "supplier_id")
    private Integer supplierId;

    @Column(name = "requested_qty")
    private Integer requestedQty;

    @Column(name = "status", columnDefinition = "generic_status_t")
    private String status;

    @Column(name = "requested_date")
    private LocalDate requestedDate;
}
