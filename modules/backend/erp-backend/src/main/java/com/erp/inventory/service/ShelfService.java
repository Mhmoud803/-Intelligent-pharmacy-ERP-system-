package com.erp.inventory.service;

import com.erp.inventory.dto.ShelfDto;
import com.erp.inventory.dto.UpsertShelfRequest;

import java.util.List;

import java.util.UUID;

public interface ShelfService {

    List<ShelfDto> getShelvesByLocation(UUID locationId);

    ShelfDto getShelf(Integer shelfId);

    ShelfDto create(UUID locationId, UpsertShelfRequest request);

    ShelfDto update(Integer shelfId, UpsertShelfRequest request);

    void delete(Integer shelfId);
}
