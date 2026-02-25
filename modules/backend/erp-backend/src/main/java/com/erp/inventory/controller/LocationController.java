package com.erp.inventory.controller;

import com.erp.inventory.dto.LocationDto;
import com.erp.inventory.dto.UpsertLocationRequest;
import com.erp.shared.enums.LocationStatus;
import com.erp.shared.enums.LocationType;
import com.erp.inventory.service.LocationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/locations")
@org.springframework.web.bind.annotation.CrossOrigin(origins = "*")
public class LocationController {

    private final LocationService locationService;

    public LocationController(LocationService locationService) {
        this.locationService = locationService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('INVENTORY_VIEW','INVENTORY_MANAGER')")
    public List<LocationDto> searchLocations(
            @RequestParam(value = "type", required = false) LocationType type,
            @RequestParam(value = "status", required = false) LocationStatus status) {
        return locationService.search(type, status);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('INVENTORY_MANAGER')")
    public LocationDto createLocation(@Valid @RequestBody UpsertLocationRequest request) {
        return locationService.create(request);
    }

    @GetMapping("/{locationId}")
    @PreAuthorize("hasAnyRole('INVENTORY_VIEW','INVENTORY_MANAGER')")
    public LocationDto getLocation(@PathVariable Integer locationId) {
        return locationService.getLocation(locationId);
    }

    @PatchMapping("/{locationId}")
    @PreAuthorize("hasRole('INVENTORY_MANAGER')")
    public LocationDto updateLocation(@PathVariable Integer locationId,
            @Valid @RequestBody UpsertLocationRequest request) {
        return locationService.update(locationId, request);
    }

    @DeleteMapping("/{locationId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('INVENTORY_MANAGER')")
    public void deleteLocation(@PathVariable Integer locationId) {
        locationService.delete(locationId);
    }
}
