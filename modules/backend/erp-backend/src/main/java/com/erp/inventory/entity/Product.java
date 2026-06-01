package com.erp.inventory.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Inventory-specific Product entity with full relationships
 * This is separate from the shared Product entity used by purchases module
 */
@Getter
@Setter
@NoArgsConstructor
@Entity(name = "InventoryProduct")
@Table(name = "products")
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "product_id", updatable = false, nullable = false)
    private UUID id;

    @Column(name = "name", length = 255, nullable = false)
    private String name;

    @Column(name = "barcode", length = 130)
    private String barcode;

    /** Odoo {@code product.product} id when linked via product sync. */
    @Column(name = "odoo_product_id")
    private Integer odooProductId;

    @Column(name = "sku", length = 64)
    private String sku;

    @Column(name = "scientific_name", length = 255)
    private String scientificName;

    @Column(name = "description")
    private String description;

    @Column(name = "manufacturer")
    private String manufacturer;

    @Column(name = "cost")
    private Integer cost;

    @Column(name = "selling_price")
    private Integer sellingPrice;

    @Column(name = "is_drug")
    private Boolean isDrug;

    @Column(name = "controlled_substance")
    private Boolean controlledSubstance;

    @Column(name = "safety_stock_min")
    private Integer safetyStockMin;

    @Column(name = "reorder_quantity")
    private Integer reorderQuantity;

    /** Optional preferred supplier for replenishment (references external Supplier). */
    @Column(name = "preferred_supplier_id")
    private Integer preferredSupplierId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "measurement_unit_id")
    private MeasurementUnit measurementUnit;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "atc_id")
    private AtcCode atcCode;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "primary_category_id")
    private Category primaryCategory;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
        name = "product_category",
        joinColumns = @JoinColumn(name = "product_id"),
        inverseJoinColumns = @JoinColumn(name = "category_id")
    )
    private Set<Category> categories = new HashSet<>();

    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, orphanRemoval = true)
    private Set<ProductIngredient> ingredients = new HashSet<>();
}
