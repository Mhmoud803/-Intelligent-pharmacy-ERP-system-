package com.erp.purchases.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Entity
@Table(name = "purchase_return_items")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PurchaseReturnItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "product_id")
    private UUID productId;

    @Column(name = "location_id")
    private UUID locationId;

    @Column(name = "quantity")
    private Integer quantity;
}
