package com.erp.inventory.service.impl;

import com.erp.inventory.dto.MeasurementUnitDto;
import com.erp.inventory.dto.UpsertMeasurementUnitRequest;
import com.erp.inventory.entity.MeasurementUnit;
import com.erp.inventory.exception.NotFoundException;
import com.erp.inventory.mapper.MeasurementUnitMapper;
import com.erp.inventory.repository.MeasurementUnitRepository;
import com.erp.inventory.service.MeasurementUnitService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class MeasurementUnitServiceImpl implements MeasurementUnitService {

    private final MeasurementUnitRepository measurementUnitRepository;
    private final MeasurementUnitMapper measurementUnitMapper;

    public MeasurementUnitServiceImpl(MeasurementUnitRepository measurementUnitRepository,
                                      MeasurementUnitMapper measurementUnitMapper) {
        this.measurementUnitRepository = measurementUnitRepository;
        this.measurementUnitMapper = measurementUnitMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public List<MeasurementUnitDto> findAll() {
        return measurementUnitRepository.findAll().stream().map(measurementUnitMapper::toDto).toList();
    }

    @Override
    public MeasurementUnitDto create(UpsertMeasurementUnitRequest request) {
        MeasurementUnit mu = new MeasurementUnit();
        apply(request, mu);
        return measurementUnitMapper.toDto(measurementUnitRepository.save(mu));
    }

    @Override
    @Transactional(readOnly = true)
    public MeasurementUnitDto getMeasurementUnit(Integer id) {
        MeasurementUnit mu = measurementUnitRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Measurement unit not found: " + id));
        return measurementUnitMapper.toDto(mu);
    }

    @Override
    public MeasurementUnitDto update(Integer id, UpsertMeasurementUnitRequest request) {
        MeasurementUnit mu = measurementUnitRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Measurement unit not found: " + id));
        apply(request, mu);
        return measurementUnitMapper.toDto(measurementUnitRepository.save(mu));
    }

    @Override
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
}
