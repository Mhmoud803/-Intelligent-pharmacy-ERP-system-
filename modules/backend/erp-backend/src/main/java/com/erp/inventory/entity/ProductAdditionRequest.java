package com.erp.inventory.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "product_addition_request")
public class ProductAdditionRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "missing_log_id")
    private Long missingLogId;

    @Column(name = "requested_name", nullable = false)
    private String requestedName;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Column(name = "requesting_location_id", nullable = false)
    private UUID requestingLocationId;

    @Column(name = "current_assigned_location_id")
    private UUID currentAssignedLocationId;

    @Column(name = "resolved_product_id")
    private UUID resolvedProductId;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private ProductAdditionRequestStatus status = ProductAdditionRequestStatus.PENDING;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
