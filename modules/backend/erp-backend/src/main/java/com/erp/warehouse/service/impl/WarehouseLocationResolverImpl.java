package com.erp.warehouse.service.impl;

import com.erp.common.service.WarehouseLocationResolver;
import com.erp.warehouse.domain.Warehouse;
import com.erp.warehouse.repo.WarehouseRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class WarehouseLocationResolverImpl implements WarehouseLocationResolver {

    private final WarehouseRepository warehouseRepository;

    @Override
    public Optional<UUID> resolveLocationId(Long warehouseId) {
        return warehouseRepository.findById(warehouseId)
                .map(Warehouse::getLocationId);
    }
}
