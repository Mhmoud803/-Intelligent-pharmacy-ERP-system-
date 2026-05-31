package com.erp.inventory.entity;

import com.erp.shared.enums.LocationStatus;
import com.erp.shared.enums.LocationType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Inventory-specific Location entity with hierarchy relationships
 */
@Getter
@Setter
@NoArgsConstructor
@Entity(name = "InventoryLocation")
@Table(name = "location")
public class Location {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "location_id", updatable = false, nullable = false)
    private UUID id;

    @Column(name = "location_name", length = 50, nullable = false)
    private String locationName;

    @Convert(converter = com.erp.inventory.converter.LocationTypeConverter.class)
    @Column(name = "location_type", length = 20, nullable = false)
    private LocationType locationType;

    @Column(name = "is_direct_to_main")
    private Boolean isDirectToMain;

    @Column(name = "address")
    private String address;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 20)
    private LocationStatus status = LocationStatus.ACTIVE;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_location_id")
    private Location parentLocation;

    @OneToMany(mappedBy = "parentLocation", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Location> childLocations = new ArrayList<>();
}
