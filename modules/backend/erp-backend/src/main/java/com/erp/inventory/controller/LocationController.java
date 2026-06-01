package com.erp.inventory.controller;

import com.erp.inventory.dto.LocationDto;
import com.erp.inventory.dto.UpsertLocationRequest;
import com.erp.shared.enums.LocationStatus;
import com.erp.shared.enums.LocationType;
import com.erp.inventory.service.LocationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/inventory/locations")
@org.springframework.web.bind.annotation.CrossOrigin(origins = "*")
public class LocationController {

    private final LocationService locationService;

    public LocationController(LocationService locationService) {
        this.locationService = locationService;
    }

    @GetMapping
    @org.springframework.security.access.prepost.PreAuthorize("isAuthenticated()")
    public List<LocationDto> searchLocations(
            @RequestParam(value = "type", required = false) LocationType type,
            @RequestParam(value = "status", required = false) LocationStatus status) {
        return locationService.search(type, status);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public LocationDto createLocation(@Valid @RequestBody UpsertLocationRequest request) {
        return locationService.create(request);
    }

    @GetMapping("/{locationId}")
    public LocationDto getLocation(@PathVariable UUID locationId) {
        return locationService.getLocation(locationId);
    }

    @PatchMapping("/{locationId}")
    public LocationDto updateLocation(@PathVariable UUID locationId,
            @Valid @RequestBody UpsertLocationRequest request) {
        return locationService.update(locationId, request);
    }

    @DeleteMapping("/{locationId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteLocation(@PathVariable UUID locationId) {
        locationService.delete(locationId);
    }
}
