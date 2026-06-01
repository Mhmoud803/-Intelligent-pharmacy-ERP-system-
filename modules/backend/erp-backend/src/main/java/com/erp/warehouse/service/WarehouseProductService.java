package com.erp.warehouse.service;

import com.erp.inventory.entity.Product;
import com.erp.inventory.repository.BatchRepository;
import com.erp.inventory.repository.ProductRepository;
import com.erp.warehouse.dto.WarehouseProductMasterDto;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class WarehouseProductService {

    private final ProductRepository productRepository;
    private final BatchRepository batchRepository;

    public WarehouseProductService(ProductRepository productRepository,
                                   BatchRepository batchRepository) {
        this.productRepository = productRepository;
        this.batchRepository = batchRepository;
    }

    public List<WarehouseProductMasterDto> getMasterProductsWithBatchCounts(UUID locationId) {
        return productRepository.findAll().stream()
                .sorted(Comparator.comparing(Product::getName, String.CASE_INSENSITIVE_ORDER))
                .map(product -> toMasterDto(product, locationId))
                .toList();
    }

    private WarehouseProductMasterDto toMasterDto(Product product, UUID locationId) {
        long batchCount = batchRepository.countActiveBatchesByProductIdAndLocationId(
                product.getId(), locationId);
        String primaryCategory = product.getPrimaryCategory() != null
                ? product.getPrimaryCategory().getName()
                : null;
        return new WarehouseProductMasterDto(
                product.getId(),
                product.getName(),
                product.getSku(),
                product.getBarcode(),
                product.getCost(),
                product.getSellingPrice(),
                primaryCategory,
                batchCount);
    }
}
