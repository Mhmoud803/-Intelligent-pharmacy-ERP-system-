package com.erp.inventory.service;

import com.erp.inventory.dto.TrackProductRequest;

public interface LocalStockService {
    void trackProduct(TrackProductRequest request);
}
