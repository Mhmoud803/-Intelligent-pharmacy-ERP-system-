package com.erp.inventory.entity;

import com.erp.inventory.enums.PaymentMethod;
import com.erp.inventory.enums.SaleStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * POS sale transaction header.
 * Each sale at a pharmacy/branch produces one SaleTransaction
 * containing one or more SaleTransactionItem line items.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "sale_transaction", indexes = {
        @Index(name = "idx_st_location", columnList = "location_id"),
        @Index(name = "idx_st_timestamp", columnList = "transaction_timestamp"),
        @Index(name = "idx_st_status", columnList = "status")
})
public class SaleTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "sale_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "location_id", nullable = false)
    private Location location;

    @Column(name = "cashier_id")
    private Integer cashierId;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_method", nullable = false, length = 20)
    private PaymentMethod paymentMethod;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private SaleStatus status = SaleStatus.COMPLETED;

    @Column(name = "total_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal totalAmount;

    @Column(name = "discount", precision = 12, scale = 2)
    private BigDecimal discount;

    @Column(name = "net_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal netAmount;

    @Column(name = "transaction_timestamp", nullable = false)
    private LocalDateTime transactionTimestamp = LocalDateTime.now();

    @Column(name = "notes")
    private String notes;

    @OneToMany(mappedBy = "saleTransaction", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<SaleTransactionItem> items = new ArrayList<>();
}


