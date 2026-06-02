package com.erp.inventory.repository;

import com.erp.inventory.entity.Location;
import com.erp.shared.enums.LocationStatus;
import com.erp.shared.enums.LocationType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;

import java.util.UUID;

public interface LocationRepository extends JpaRepository<Location, UUID>, JpaSpecificationExecutor<Location> {

    List<Location> findByLocationType(LocationType type);

    List<Location> findByStatus(LocationStatus status);

    List<Location> findByLocationTypeAndStatus(LocationType type, LocationStatus status);

    @org.springframework.data.jpa.repository.Query(value = "SELECT * FROM location WHERE parent_location_id = :parentId AND LOWER(location_type) = LOWER(:type)", nativeQuery = true)
    List<Location> findByParentLocation_IdAndLocationTypeIgnoreCase(@org.springframework.data.repository.query.Param("parentId") UUID parentId, @org.springframework.data.repository.query.Param("type") String type);
}
