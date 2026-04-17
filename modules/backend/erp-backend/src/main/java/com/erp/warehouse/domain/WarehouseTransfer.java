package com.erp.warehouse.domain;

import com.erp.warehouse.enums.TransferStatus;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Warehouse transfer header – tracks a transfer between two warehouses.
 */
@Entity
@Table(name = "warehouse_transfer", indexes = {
        @Index(name = "idx_wt_source_warehouse", columnList = "source_warehouse_id"),
        @Index(name = "idx_wt_dest_warehouse", columnList = "destination_warehouse_id"),
        @Index(name = "idx_wt_status", columnList = "status")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
public class WarehouseTransfer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "source_warehouse_id", nullable = false)
    private Warehouse sourceWarehouse;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "destination_warehouse_id", nullable = false)
    private Warehouse destinationWarehouse;

    @Column(name = "transfer_date", nullable = false)
    private LocalDate transferDate = LocalDate.now();

    @Column(name = "total_quantity", nullable = false)
    private Integer totalQuantity = 0;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private TransferStatus status = TransferStatus.PENDING;

    @OneToMany(mappedBy = "warehouseTransfer", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<TransferItem> items = new ArrayList<>();
}
