package com.erp.warehouse.domain;

import com.erp.inventory.entity.Product;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Per-product reorder threshold.
 * product_id is UNIQUE – one threshold per product.
 */
@Entity
@Table(name = "reorder_level", uniqueConstraints = {
        @UniqueConstraint(name = "uq_rl_product", columnNames = "product_id")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ReorderLevel {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false, unique = true)
    private Product product;

    @Column(name = "reorder_threshold", nullable = false)
    private Integer reorderThreshold;
}
