package com.erp.inventory.service;

import com.erp.inventory.dto.LocationDto;
import com.erp.inventory.dto.UpsertLocationRequest;
import com.erp.shared.enums.LocationStatus;
import com.erp.shared.enums.LocationType;

import java.util.List;

public interface LocationService {

    List<LocationDto> search(LocationType type, LocationStatus status);

    LocationDto create(UpsertLocationRequest request);

    LocationDto getLocation(Integer locationId);

    LocationDto update(Integer locationId, UpsertLocationRequest request);

    void delete(Integer locationId);
}
