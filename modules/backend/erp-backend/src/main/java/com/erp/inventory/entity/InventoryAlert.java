package com.erp.inventory.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/**
 * Stored alerts for expiry, low-stock, stock-out (POV-INV-032).
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "inventory_alert")
public class InventoryAlert {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private java.util.UUID id;

    @Column(name = "alert_type", length = 30, nullable = false)
    private String alertType;

    @Column(name = "product_id")
    private java.util.UUID productId;

    @Column(name = "batch_id")
    private java.util.UUID batchId;

    @Column(name = "message", length = 500, nullable = false)
    private String message;

    @Column(name = "read_flag", nullable = false)
    private Boolean readFlag = false;

    @Column(name = "location_id")
    private java.util.UUID locationId;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();
}
