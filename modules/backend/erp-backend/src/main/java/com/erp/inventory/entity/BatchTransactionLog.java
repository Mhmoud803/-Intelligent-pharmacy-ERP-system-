package com.erp.inventory.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/**
 * Immutable log of batch movements (POV-INV-010, POV-INV-012 financial loss).
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "batch_transaction_log")
public class BatchTransactionLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "batch_id", nullable = false)
    private java.util.UUID batchId;

    @Column(name = "operation_type", length = 20, nullable = false)
    private String operationType;

    @Column(name = "quantity_before")
    private Integer quantityBefore;

    @Column(name = "quantity_after")
    private Integer quantityAfter;

    @Column(name = "quantity_delta")
    private Integer quantityDelta;

    @Column(name = "financial_loss_cents")
    private Long financialLossCents;

    @Column(name = "user_identifier", length = 255)
    private String userIdentifier;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();
}
