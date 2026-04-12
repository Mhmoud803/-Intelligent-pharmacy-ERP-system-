package com.erp.inventory.controller;

import com.erp.inventory.dto.ShelfDto;
import com.erp.inventory.dto.UpsertShelfRequest;
import com.erp.inventory.service.ShelfService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@org.springframework.web.bind.annotation.CrossOrigin(origins = "*")
public class ShelfController {

    private final ShelfService shelfService;

    public ShelfController(ShelfService shelfService) {
        this.shelfService = shelfService;
    }

    @GetMapping("/locations/{locationId}/shelves")
    @PreAuthorize("hasAnyRole('INVENTORY_VIEW','INVENTORY_MANAGER')")
    public List<ShelfDto> getShelvesByLocation(@PathVariable Integer locationId) {
        return shelfService.getShelvesByLocation(locationId);
    }

    @PostMapping("/locations/{locationId}/shelves")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('INVENTORY_MANAGER')")
    public ShelfDto createShelf(@PathVariable Integer locationId,
            @Valid @RequestBody UpsertShelfRequest request) {
        return shelfService.create(locationId, request);
    }

    @GetMapping("/shelves/{shelfId}")
    @PreAuthorize("hasAnyRole('INVENTORY_VIEW','INVENTORY_MANAGER')")
    public ShelfDto getShelf(@PathVariable Integer shelfId) {
        return shelfService.getShelf(shelfId);
    }

    @PatchMapping("/shelves/{shelfId}")
    @PreAuthorize("hasRole('INVENTORY_MANAGER')")
    public ShelfDto updateShelf(@PathVariable Integer shelfId,
            @Valid @RequestBody UpsertShelfRequest request) {
        return shelfService.update(shelfId, request);
    }

    @DeleteMapping("/shelves/{shelfId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('INVENTORY_MANAGER')")
    public void deleteShelf(@PathVariable Integer shelfId) {
        shelfService.delete(shelfId);
    }
}
