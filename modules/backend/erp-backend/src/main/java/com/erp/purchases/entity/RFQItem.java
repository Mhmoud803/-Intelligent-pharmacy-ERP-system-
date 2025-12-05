package com.erp.purchases.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "RFQ_items")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RFQItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "RFQ_item_id")
    private Long rfqItemId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "RFQ_id")
    private RFQ rfq;

    @Column(name = "Product_id")
    private Integer productId;

    @Column(name = "Qty")
    private Integer qty;
}

