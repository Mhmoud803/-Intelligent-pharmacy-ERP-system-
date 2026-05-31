package com.erp.inventory.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/**
 * Immutable audit log for product updates (POV-INV-006).
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "product_audit_log")
public class ProductAuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "product_id", nullable = false)
    private java.util.UUID productId;

    @Column(name = "user_id")
    private Integer userId;

    @Column(name = "user_identifier", length = 255)
    private String userIdentifier;

    @Column(name = "action", length = 20, nullable = false)
    private String action;

    @Column(name = "old_values", columnDefinition = "TEXT")
    private String oldValues;

    @Column(name = "new_values", columnDefinition = "TEXT")
    private String newValues;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();
}
