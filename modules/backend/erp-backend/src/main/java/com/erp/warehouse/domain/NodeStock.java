package com.erp.warehouse.domain;

import com.erp.inventory.entity.Product;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "node_stock", uniqueConstraints = {
        @UniqueConstraint(name = "uq_node_product", columnNames = {"node_id", "product_id"})
})
@Data
@NoArgsConstructor
@AllArgsConstructor
public class NodeStock {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "node_id", nullable = false)
    private InventoryNode node;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(name = "available_quantity", nullable = false)
    private Integer availableQuantity = 0;
}
