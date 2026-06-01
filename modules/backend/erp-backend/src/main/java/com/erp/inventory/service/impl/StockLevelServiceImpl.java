package com.erp.inventory.service.impl;

import com.erp.inventory.dto.StockLevelDto;
import com.erp.inventory.dto.UpsertStockLevelRequest;
import com.erp.inventory.entity.Location;
import com.erp.inventory.entity.Product;
import com.erp.inventory.entity.StockLevel;
import com.erp.inventory.entity.StockLevelTransaction;
import com.erp.inventory.exception.NotFoundException;
import com.erp.inventory.mapper.StockLevelMapper;
import com.erp.inventory.repository.LocationRepository;
import com.erp.inventory.repository.ProductRepository;
import com.erp.inventory.repository.StockLevelRepository;
import com.erp.inventory.repository.StockLevelTransactionRepository;
import com.erp.inventory.repository.BatchRepository;
import com.erp.inventory.service.StockLevelService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class StockLevelServiceImpl implements StockLevelService {

    private final StockLevelRepository stockLevelRepository;
    private final StockLevelTransactionRepository stockLevelTransactionRepository;
    private final ProductRepository productRepository;
    private final LocationRepository locationRepository;
    private final BatchRepository batchRepository;
    private final StockLevelMapper stockLevelMapper;

    public StockLevelServiceImpl(StockLevelRepository stockLevelRepository,
                                 StockLevelTransactionRepository stockLevelTransactionRepository,
                                 ProductRepository productRepository,
                                 LocationRepository locationRepository,
                                 BatchRepository batchRepository,
                                 StockLevelMapper stockLevelMapper) {
        this.stockLevelRepository = stockLevelRepository;
        this.stockLevelTransactionRepository = stockLevelTransactionRepository;
        this.productRepository = productRepository;
        this.locationRepository = locationRepository;
        this.batchRepository = batchRepository;
        this.stockLevelMapper = stockLevelMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public List<StockLevelDto> search(UUID productId, UUID locationId) {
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
        return stockLevels.stream().map(sl -> {
            Integer totalValidQuantity = batchRepository.calculateTotalValidQuantity(sl.getLocation().getId(), sl.getProduct().getId());
            return stockLevelMapper.toDto(sl, totalValidQuantity);
        }).toList();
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
        StockLevel saved = stockLevelRepository.save(stockLevel);
        StockLevelTransaction tx = new StockLevelTransaction();
        tx.setStockLevelId(saved.getId());
        tx.setOperationType("CREATE");
        tx.setQuantityBefore(null);
        tx.setQuantityAfter(saved.getOnHandQuantity());
        tx.setUserIdentifier(currentUserIdentifier());
        stockLevelTransactionRepository.save(tx);
        return stockLevelMapper.toDto(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public StockLevelDto getStockLevel(UUID id) {
        return stockLevelMapper.toDto(findStockLevel(id));
    }

    @Override
    public StockLevelDto update(UUID id, UpsertStockLevelRequest request) {
        if (request.onHandQuantity() != null && request.onHandQuantity() < 0) {
            throw new IllegalArgumentException("On-hand quantity must be non-negative");
        }
        StockLevel stockLevel = findStockLevel(id);
        Integer qtyBefore = stockLevel.getOnHandQuantity();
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
        StockLevel saved = stockLevelRepository.save(stockLevel);
        StockLevelTransaction tx = new StockLevelTransaction();
        tx.setStockLevelId(saved.getId());
        tx.setOperationType("UPDATE");
        tx.setQuantityBefore(qtyBefore);
        tx.setQuantityAfter(saved.getOnHandQuantity());
        tx.setUserIdentifier(currentUserIdentifier());
        stockLevelTransactionRepository.save(tx);
        return stockLevelMapper.toDto(saved);
    }

    @Override
    public void delete(UUID id) {
        stockLevelRepository.delete(findStockLevel(id));
    }

    private StockLevel findStockLevel(UUID id) {
        return stockLevelRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Stock level not found: " + id));
    }

    private static String currentUserIdentifier() {
        return "system";
    }
}
