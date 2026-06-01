package com.erp.warehouse.domain;

import com.erp.warehouse.enums.WarehouseReturnStatus;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "warehouse_return")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class WarehouseReturn {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "return_id")
    private Long id;

    @Column(name = "transfer_id", nullable = false)
    private Long transferId;

    @Column(name = "return_date", nullable = false)
    private LocalDate returnDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private WarehouseReturnStatus status;

    @OneToMany(mappedBy = "warehouseReturn", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<WarehouseReturnItem> items = new ArrayList<>();
}
