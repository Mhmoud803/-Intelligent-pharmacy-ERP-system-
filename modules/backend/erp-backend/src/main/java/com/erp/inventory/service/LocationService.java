package com.erp.inventory.service;

import com.erp.inventory.dto.LocationDto;
import com.erp.inventory.dto.UpsertLocationRequest;
import com.erp.shared.enums.LocationStatus;
import com.erp.shared.enums.LocationType;

import java.util.List;
import java.util.UUID;

public interface LocationService {

    List<LocationDto> search(LocationType type, LocationStatus status);

    LocationDto create(UpsertLocationRequest request);

    LocationDto getLocation(UUID locationId);

    LocationDto update(UUID locationId, UpsertLocationRequest request);

    void delete(UUID locationId);
}
