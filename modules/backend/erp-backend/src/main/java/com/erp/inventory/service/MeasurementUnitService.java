package com.erp.inventory.service;

import com.erp.inventory.dto.MeasurementUnitDto;
import com.erp.inventory.dto.UpsertMeasurementUnitRequest;
import com.erp.inventory.entity.MeasurementUnit;
import com.erp.inventory.exception.NotFoundException;
import com.erp.inventory.repository.MeasurementUnitRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class MeasurementUnitService {

    private final MeasurementUnitRepository measurementUnitRepository;

    public MeasurementUnitService(MeasurementUnitRepository measurementUnitRepository) {
        this.measurementUnitRepository = measurementUnitRepository;
    }

    @Transactional(readOnly = true)
    public List<MeasurementUnitDto> findAll() {
        return measurementUnitRepository.findAll().stream()
                .map(this::toDto)
                .toList();
    }

    public MeasurementUnitDto create(UpsertMeasurementUnitRequest request) {
        MeasurementUnit mu = new MeasurementUnit();
        apply(request, mu);
        return toDto(measurementUnitRepository.save(mu));
    }

    @Transactional(readOnly = true)
    public MeasurementUnitDto getMeasurementUnit(Integer id) {
        MeasurementUnit mu = measurementUnitRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Measurement unit not found: " + id));
        return toDto(mu);
    }

    public MeasurementUnitDto update(Integer id, UpsertMeasurementUnitRequest request) {
        MeasurementUnit mu = measurementUnitRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Measurement unit not found: " + id));
        apply(request, mu);
        return toDto(measurementUnitRepository.save(mu));
    }

    public void delete(Integer id) {
        if (!measurementUnitRepository.existsById(id)) {
            throw new NotFoundException("Measurement unit not found: " + id);
        }
        measurementUnitRepository.deleteById(id);
    }

    private void apply(UpsertMeasurementUnitRequest request, MeasurementUnit mu) {
        mu.setName(request.name());
        mu.setBaseUnit(request.isBaseUnit());
        mu.setConversionFactor(request.conversionFactor());
        mu.setDescription(request.description());
        mu.setSymbol(request.code());
    }

    private MeasurementUnitDto toDto(MeasurementUnit mu) {
        return new MeasurementUnitDto(
                mu.getId(),
                mu.getName(),
                mu.getBaseUnit(),
                mu.getConversionFactor(),
                mu.getDescription(),
                mu.getSymbol());
    }
}
