package com.erp.inventory.service.impl;

import com.erp.inventory.dto.StockLevelDto;
import com.erp.inventory.dto.UpsertStockLevelRequest;
import com.erp.inventory.entity.Location;
import com.erp.inventory.entity.Product;
import com.erp.inventory.entity.StockLevel;
import com.erp.inventory.exception.NotFoundException;
import com.erp.inventory.mapper.StockLevelMapper;
import com.erp.inventory.repository.LocationRepository;
import com.erp.inventory.repository.ProductRepository;
import com.erp.inventory.repository.StockLevelRepository;
import com.erp.inventory.service.StockLevelService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class StockLevelServiceImpl implements StockLevelService {

    private final StockLevelRepository stockLevelRepository;
    private final ProductRepository productRepository;
    private final LocationRepository locationRepository;
    private final StockLevelMapper stockLevelMapper;

    public StockLevelServiceImpl(StockLevelRepository stockLevelRepository,
                                 ProductRepository productRepository,
                                 LocationRepository locationRepository,
                                 StockLevelMapper stockLevelMapper) {
        this.stockLevelRepository = stockLevelRepository;
        this.productRepository = productRepository;
        this.locationRepository = locationRepository;
        this.stockLevelMapper = stockLevelMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public List<StockLevelDto> search(Integer productId, Integer locationId) {
        List<StockLevel> stockLevels;
        if (productId != null && locationId != null) {
            stockLevels = stockLevelRepository.findByProductIdAndLocationId(productId, locationId)
                    .map(List::of).orElse(List.of());
        } else if (productId != null) {
            stockLevels = stockLevelRepository.findByProductId(productId);
        } else if (locationId != null) {
            stockLevels = stockLevelRepository.findByLocationId(locationId);
        } else {
            stockLevels = stockLevelRepository.findAll();
        }
        return stockLevels.stream().map(stockLevelMapper::toDto).toList();
    }

    @Override
    public StockLevelDto create(UpsertStockLevelRequest request) {
        if (request.onHandQuantity() != null && request.onHandQuantity() < 0) {
            throw new IllegalArgumentException("On-hand quantity must be non-negative");
        }
        Product product = productRepository.findById(request.productId())
                .orElseThrow(() -> new NotFoundException("Product not found: " + request.productId()));
        Location location = locationRepository.findById(request.locationId())
                .orElseThrow(() -> new NotFoundException("Location not found: " + request.locationId()));
        StockLevel stockLevel = stockLevelRepository.findByProductIdAndLocationId(request.productId(), request.locationId())
                .orElseGet(() -> {
                    StockLevel sl = new StockLevel();
                    sl.setProduct(product);
                    sl.setLocation(location);
                    return sl;
                });
        stockLevel.setStockType(request.stockType());
        stockLevel.setOnHandQuantity(request.onHandQuantity());
        stockLevel.setDispatchMethod(request.dispatchMethod());
        return stockLevelMapper.toDto(stockLevelRepository.save(stockLevel));
    }

    @Override
    @Transactional(readOnly = true)
    public StockLevelDto getStockLevel(Integer id) {
        return stockLevelMapper.toDto(findStockLevel(id));
    }

    @Override
    public StockLevelDto update(Integer id, UpsertStockLevelRequest request) {
        if (request.onHandQuantity() != null && request.onHandQuantity() < 0) {
            throw new IllegalArgumentException("On-hand quantity must be non-negative");
        }
        StockLevel stockLevel = findStockLevel(id);
        if (request.productId() != null && !request.productId().equals(stockLevel.getProduct().getId())) {
            Product product = productRepository.findById(request.productId())
                    .orElseThrow(() -> new NotFoundException("Product not found: " + request.productId()));
            stockLevel.setProduct(product);
        }
        if (request.locationId() != null && !request.locationId().equals(stockLevel.getLocation().getId())) {
            Location location = locationRepository.findById(request.locationId())
                    .orElseThrow(() -> new NotFoundException("Location not found: " + request.locationId()));
            stockLevel.setLocation(location);
        }
        if (request.stockType() != null) stockLevel.setStockType(request.stockType());
        if (request.onHandQuantity() != null) stockLevel.setOnHandQuantity(request.onHandQuantity());
        if (request.dispatchMethod() != null) stockLevel.setDispatchMethod(request.dispatchMethod());
        return stockLevelMapper.toDto(stockLevel);
    }

    @Override
    public void delete(Integer id) {
        stockLevelRepository.delete(findStockLevel(id));
    }

    private StockLevel findStockLevel(Integer id) {
        return stockLevelRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Stock level not found: " + id));
    }
}
