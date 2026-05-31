package com.erp.purchases.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Entity
@Table(name = "rfq_items")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RFQItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "rfq_item_id")
    private Long rfqItemId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "rfq_id")
    private RFQ rfq;

    @Column(name = "product_id")
    private UUID productId;

    @Column(name = "qty")
    private Integer qty;
}

