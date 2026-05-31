package com.erp.shared.entity;

import com.erp.shared.enums.LocationStatus;
import com.erp.shared.enums.LocationType;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.HashSet;
import java.util.Set;

/**
 * Location POJO - shared across modules for warehouse/store locations
 */
@Getter
@Setter
@NoArgsConstructor
public class Location {
    private Integer id;
    private String locationName;
    private LocationType locationType;
    private Location parentLocation;
    private Boolean isDirectToMain;
    private String address;
    private LocationStatus status;
    private Set<Location> childLocations = new HashSet<>();
}
