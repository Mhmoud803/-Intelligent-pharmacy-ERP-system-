package com.erp.inventory.controller;

import com.erp.inventory.dto.MeasurementUnitDto;
import com.erp.inventory.dto.UpsertMeasurementUnitRequest;
import com.erp.inventory.service.MeasurementUnitService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/measurement-units")
@org.springframework.web.bind.annotation.CrossOrigin(origins = "*")
public class MeasurementUnitController {

    private final MeasurementUnitService measurementUnitService;

    public MeasurementUnitController(MeasurementUnitService measurementUnitService) {
        this.measurementUnitService = measurementUnitService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('INVENTORY_VIEW','INVENTORY_MANAGER')")
    public List<MeasurementUnitDto> getMeasurementUnits() {
        return measurementUnitService.findAll();
    }

    @GetMapping("/{muId}")
    @PreAuthorize("hasAnyRole('INVENTORY_VIEW','INVENTORY_MANAGER')")
    public MeasurementUnitDto getMeasurementUnit(@PathVariable Integer muId) {
        return measurementUnitService.getMeasurementUnit(muId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('INVENTORY_MANAGER')")
    public MeasurementUnitDto createMeasurementUnit(
            @Valid @RequestBody UpsertMeasurementUnitRequest request) {
        return measurementUnitService.create(request);
    }

    @PatchMapping("/{muId}")
    @PreAuthorize("hasRole('INVENTORY_MANAGER')")
    public MeasurementUnitDto updateMeasurementUnit(
            @PathVariable Integer muId,
            @Valid @RequestBody UpsertMeasurementUnitRequest request) {
        return measurementUnitService.update(muId, request);
    }

    @DeleteMapping("/{muId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('INVENTORY_MANAGER')")
    public void deleteMeasurementUnit(@PathVariable Integer muId) {
        measurementUnitService.delete(muId);
    }
}
