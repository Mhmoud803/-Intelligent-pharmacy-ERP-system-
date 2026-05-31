package com.erp.inventory.controller;

import com.erp.inventory.dto.ShelfDto;
import com.erp.inventory.dto.UpsertShelfRequest;
import com.erp.inventory.service.ShelfService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/inventory")
@org.springframework.web.bind.annotation.CrossOrigin(origins = "*")
public class ShelfController {

    private final ShelfService shelfService;

    public ShelfController(ShelfService shelfService) {
        this.shelfService = shelfService;
    }

    @GetMapping("/locations/{locationId}/shelves")
    public List<ShelfDto> getShelvesByLocation(@PathVariable UUID locationId) {
        return shelfService.getShelvesByLocation(locationId);
    }

    @PostMapping("/locations/{locationId}/shelves")
    @ResponseStatus(HttpStatus.CREATED)
    public ShelfDto createShelf(@PathVariable UUID locationId,
            @Valid @RequestBody UpsertShelfRequest request) {
        return shelfService.create(locationId, request);
    }

    @GetMapping("/shelves/{shelfId}")
    public ShelfDto getShelf(@PathVariable Integer shelfId) {
        return shelfService.getShelf(shelfId);
    }

    @PatchMapping("/shelves/{shelfId}")
    public ShelfDto updateShelf(@PathVariable Integer shelfId,
            @Valid @RequestBody UpsertShelfRequest request) {
        return shelfService.update(shelfId, request);
    }

    @DeleteMapping("/shelves/{shelfId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteShelf(@PathVariable Integer shelfId) {
        shelfService.delete(shelfId);
    }
}
