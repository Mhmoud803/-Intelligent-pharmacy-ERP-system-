package com.erp.inventory.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

/**
 * Immutable log of stock-level changes (POV-INV-044).
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "stock_level_transaction")
public class StockLevelTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "stock_level_id", nullable = false)
    private UUID stockLevelId;

    @Column(name = "operation_type", length = 20, nullable = false)
    private String operationType;

    @Column(name = "quantity_before")
    private Integer quantityBefore;

    @Column(name = "quantity_after")
    private Integer quantityAfter;

    @Column(name = "user_identifier", length = 255)
    private String userIdentifier;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();
}
