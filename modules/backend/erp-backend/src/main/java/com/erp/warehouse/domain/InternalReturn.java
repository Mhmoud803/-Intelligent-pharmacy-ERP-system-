package com.erp.warehouse.domain;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "internal_return")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class InternalReturn {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "stock_transfer_id")
    private Long stockTransferId;

    @Column(name = "product_id")
    private UUID productId;

    @Column(name = "quantity")
    private Integer quantity;

    @Column(name = "is_defective")
    private Boolean isDefective;

    @Column(name = "reason")
    private String reason;

    @Column(name = "return_date")
    private LocalDate returnDate = LocalDate.now();
}
