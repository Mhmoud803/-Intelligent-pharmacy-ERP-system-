package com.erp.inventory.service;

import com.erp.inventory.dto.ShelfDto;
import com.erp.inventory.dto.UpsertShelfRequest;

import java.util.List;

public interface ShelfService {

    List<ShelfDto> getShelvesByLocation(Integer locationId);

    ShelfDto getShelf(Integer shelfId);

    ShelfDto create(Integer locationId, UpsertShelfRequest request);

    ShelfDto update(Integer shelfId, UpsertShelfRequest request);

    void delete(Integer shelfId);
}
