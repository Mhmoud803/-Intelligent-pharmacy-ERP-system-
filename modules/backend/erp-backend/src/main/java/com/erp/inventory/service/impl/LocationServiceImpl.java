package com.erp.inventory.service.impl;

import com.erp.inventory.dto.LocationDto;
import com.erp.inventory.dto.UpsertLocationRequest;
import com.erp.inventory.entity.Location;
import com.erp.inventory.exception.NotFoundException;
import com.erp.inventory.mapper.LocationMapper;
import com.erp.inventory.repository.LocationRepository;
import com.erp.inventory.service.LocationService;
import com.erp.shared.enums.LocationStatus;
import com.erp.shared.enums.LocationType;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

import static com.erp.inventory.service.LocationSpecifications.*;

@Service
@Transactional
public class LocationServiceImpl implements LocationService {

    private final LocationRepository locationRepository;
    private final LocationMapper locationMapper;

    public LocationServiceImpl(LocationRepository locationRepository, LocationMapper locationMapper) {
        this.locationRepository = locationRepository;
        this.locationMapper = locationMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public List<LocationDto> search(LocationType type, LocationStatus status) {
        Specification<Location> spec = Specification.where(hasType(type)).and(hasStatus(status));
        return locationRepository.findAll(spec).stream().map(locationMapper::toDto).toList();
    }

    @Override
    public LocationDto create(UpsertLocationRequest request) {
        Location location = new Location();
        location.setLocationName(request.locationName());
        location.setLocationType(request.locationType());
        location.setIsDirectToMain(request.isDirectToMain());
        location.setAddress(request.address());
        location.setStatus(request.status() != null ? request.status() : LocationStatus.ACTIVE);
        if (request.parentLocationId() != null) {
            Location parent = locationRepository.findById(request.parentLocationId())
                    .orElseThrow(() -> new NotFoundException("Parent location not found: " + request.parentLocationId()));
            location.setParentLocation(parent);
        }
        return locationMapper.toDto(locationRepository.save(location));
    }

    @Override
    @Transactional(readOnly = true)
    public LocationDto getLocation(UUID locationId) {
        return locationMapper.toDto(findLocation(locationId));
    }

    @Override
    public LocationDto update(UUID locationId, UpsertLocationRequest request) {
        Location location = findLocation(locationId);
        if (request.locationName() != null) location.setLocationName(request.locationName());
        if (request.locationType() != null) location.setLocationType(request.locationType());
        if (request.isDirectToMain() != null) location.setIsDirectToMain(request.isDirectToMain());
        if (request.address() != null) location.setAddress(request.address());
        if (request.status() != null) location.setStatus(request.status());
        if (request.parentLocationId() != null) {
            Location parent = locationRepository.findById(request.parentLocationId())
                    .orElseThrow(() -> new NotFoundException("Parent location not found: " + request.parentLocationId()));
            location.setParentLocation(parent);
        } else if (request.parentLocationId() == null && location.getParentLocation() != null) {
            location.setParentLocation(null);
        }
        return locationMapper.toDto(locationRepository.save(location));
    }

    @Override
    public void delete(UUID locationId) {
        locationRepository.delete(findLocation(locationId));
    }

    private Location findLocation(UUID locationId) {
        return locationRepository.findById(locationId)
                .orElseThrow(() -> new NotFoundException("Location not found: " + locationId));
    }
}
