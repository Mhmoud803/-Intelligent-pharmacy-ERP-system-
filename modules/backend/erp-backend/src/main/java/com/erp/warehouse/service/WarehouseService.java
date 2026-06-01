package com.erp.warehouse.service;

import com.erp.warehouse.domain.Warehouse;
import com.erp.warehouse.exception.WarehouseNotFoundException;
import com.erp.warehouse.repo.WarehouseRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class WarehouseService {

    private final WarehouseRepository warehouseRepository;

    public WarehouseService(WarehouseRepository warehouseRepository) {
        this.warehouseRepository = warehouseRepository;
    }

    public Warehouse create(String name, String location, Integer capacity, UUID locationId) {
        if (warehouseRepository.existsByName(name)) {
            throw new IllegalArgumentException("Warehouse with name '" + name + "' already exists");
        }
        Warehouse wh = new Warehouse();
        wh.setName(name);
        wh.setLocation(location);
        wh.setCapacity(capacity);
        wh.setLocationId(locationId);
        return warehouseRepository.save(wh);
    }

    @Transactional(readOnly = true)
    public Warehouse getById(Long id) {
        return warehouseRepository.findById(id)
                .orElseThrow(() -> new WarehouseNotFoundException("Warehouse not found: " + id));
    }

    @Transactional(readOnly = true)
    public Warehouse getByLocationId(UUID locationId) {
        return warehouseRepository.findByLocationId(locationId)
                .orElseThrow(() -> new WarehouseNotFoundException(
                        "No warehouse linked to location: " + locationId));
    }

    @Transactional(readOnly = true)
    public List<Warehouse> getAll() {
        return warehouseRepository.findAll();
    }

    @Transactional(readOnly = true)
    public List<com.erp.common.dto.LookupDto> findAllLookups() {
        return warehouseRepository.findAllLookups();
    }

    public Warehouse update(Long id, String name, String location, Integer capacity, UUID locationId) {
        Warehouse wh = getById(id);
        if (name != null) wh.setName(name);
        if (location != null) wh.setLocation(location);
        if (capacity != null) wh.setCapacity(capacity);
        if (locationId != null) wh.setLocationId(locationId);
        return warehouseRepository.save(wh);
    }

    public void delete(Long id) {
        Warehouse wh = getById(id);
        warehouseRepository.delete(wh);
    }
}
