package com.erp.inventory.service.impl;

import com.erp.inventory.dto.ShelfDto;
import com.erp.inventory.dto.UpsertShelfRequest;
import com.erp.inventory.entity.Location;
import com.erp.inventory.entity.Shelf;
import com.erp.inventory.exception.NotFoundException;
import com.erp.inventory.mapper.ShelfMapper;
import com.erp.inventory.repository.LocationRepository;
import com.erp.inventory.repository.ShelfRepository;
import com.erp.inventory.service.ShelfService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class ShelfServiceImpl implements ShelfService {

    private final ShelfRepository shelfRepository;
    private final LocationRepository locationRepository;
    private final ShelfMapper shelfMapper;

    public ShelfServiceImpl(ShelfRepository shelfRepository,
                             LocationRepository locationRepository,
                             ShelfMapper shelfMapper) {
        this.shelfRepository = shelfRepository;
        this.locationRepository = locationRepository;
        this.shelfMapper = shelfMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ShelfDto> getShelvesByLocation(UUID locationId) {
        return shelfRepository.findByLocationId(locationId).stream().map(shelfMapper::toDto).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ShelfDto getShelf(Integer shelfId) {
        return shelfMapper.toDto(findShelf(shelfId));
    }

    @Override
    public ShelfDto create(UUID locationId, UpsertShelfRequest request) {
        Location location = locationRepository.findById(locationId)
                .orElseThrow(() -> new NotFoundException("Location not found: " + locationId));
        Shelf shelf = new Shelf();
        shelf.setLocation(location);
        shelf.setOnHandQty(request.onHandQty());
        shelf.setDispatchMethod(request.dispatchMethod());
        return shelfMapper.toDto(shelfRepository.save(shelf));
    }

    @Override
    public ShelfDto update(Integer shelfId, UpsertShelfRequest request) {
        Shelf shelf = findShelf(shelfId);
        if (request.locationId() != null && !request.locationId().equals(shelf.getLocation().getId())) {
            Location location = locationRepository.findById(request.locationId())
                    .orElseThrow(() -> new NotFoundException("Location not found: " + request.locationId()));
            shelf.setLocation(location);
        }
        if (request.onHandQty() != null) shelf.setOnHandQty(request.onHandQty());
        if (request.dispatchMethod() != null) shelf.setDispatchMethod(request.dispatchMethod());
        return shelfMapper.toDto(shelf);
    }

    @Override
    public void delete(Integer shelfId) {
        shelfRepository.delete(findShelf(shelfId));
    }

    private Shelf findShelf(Integer shelfId) {
        return shelfRepository.findById(shelfId)
                .orElseThrow(() -> new NotFoundException("Shelf not found: " + shelfId));
    }
}
