package com.erp.inventory.service.impl;

import com.erp.inventory.dto.TrackProductRequest;
import com.erp.inventory.entity.Location;
import com.erp.inventory.entity.Product;
import com.erp.inventory.entity.StockLevel;
import com.erp.inventory.repository.LocationRepository;
import com.erp.inventory.repository.ProductRepository;
import com.erp.inventory.repository.StockLevelRepository;
import com.erp.inventory.service.LocalStockService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class LocalStockServiceImpl implements LocalStockService {

    private final StockLevelRepository stockLevelRepository;
    private final ProductRepository productRepository;
    private final LocationRepository locationRepository;

    @Override
    @Transactional
    public void trackProduct(TrackProductRequest request) {
        Optional<StockLevel> stockLevelOpt = stockLevelRepository.findByProductIdAndLocationId(
                request.getProductId(), 
                request.getLocationId()
        );

        if (stockLevelOpt.isPresent()) {
            return;
        }

        Product product = productRepository.findById(request.getProductId())
                .orElseThrow(() -> new IllegalArgumentException("Product not found with id: " + request.getProductId()));
        Location location = locationRepository.findById(request.getLocationId())
                .orElseThrow(() -> new IllegalArgumentException("Location not found with id: " + request.getLocationId()));

        StockLevel stockLevel = new StockLevel();
        stockLevel.setProduct(product);
        stockLevel.setLocation(location);
        stockLevel.setOnHandQuantity(0);
        stockLevel.setMinStockLevel(request.getMinStockLevel());
        stockLevel.setStockType("AVAILABLE");

        stockLevelRepository.save(stockLevel);
    }
}
