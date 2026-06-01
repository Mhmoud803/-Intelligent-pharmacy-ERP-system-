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

    List<Location> findByParentLocation_IdAndLocationType(UUID parentId, LocationType type);
}
