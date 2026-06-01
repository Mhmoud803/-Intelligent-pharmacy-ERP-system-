package com.erp.warehouse.mapper;

import com.erp.warehouse.domain.Warehouse;
import com.erp.warehouse.dto.WarehouseResponse;

import java.util.List;

public final class WarehouseMapper {

    private WarehouseMapper() {}

    public static WarehouseResponse toResponse(Warehouse warehouse) {
        return new WarehouseResponse(
                warehouse.getId(),
                warehouse.getName(),
                warehouse.getLocation(),
                warehouse.getCapacity(),
                warehouse.getLocationId(),
                Boolean.TRUE.equals(warehouse.getIsMainWarehouse())
        );
    }

    public static List<WarehouseResponse> toResponseList(List<Warehouse> warehouses) {
        return warehouses.stream().map(WarehouseMapper::toResponse).toList();
    }
}
