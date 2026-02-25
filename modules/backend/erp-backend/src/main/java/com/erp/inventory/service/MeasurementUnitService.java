package com.erp.inventory.service;

import com.erp.inventory.dto.MeasurementUnitDto;
import com.erp.inventory.dto.UpsertMeasurementUnitRequest;

import java.util.List;

public interface MeasurementUnitService {

    List<MeasurementUnitDto> findAll();

    MeasurementUnitDto create(UpsertMeasurementUnitRequest request);

    MeasurementUnitDto getMeasurementUnit(Integer id);

    MeasurementUnitDto update(Integer id, UpsertMeasurementUnitRequest request);

    void delete(Integer id);
}
