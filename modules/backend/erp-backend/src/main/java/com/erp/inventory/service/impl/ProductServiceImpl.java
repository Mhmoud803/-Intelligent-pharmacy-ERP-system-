package com.erp.inventory.service.impl;

import com.erp.inventory.dto.*;
import com.erp.inventory.entity.AtcCode;
import com.erp.inventory.entity.Category;
import com.erp.inventory.entity.Ingredient;
import com.erp.inventory.entity.MeasurementUnit;
import com.erp.inventory.entity.Product;
import com.erp.inventory.entity.ProductIngredient;
import com.erp.inventory.exception.NotFoundException;
import com.erp.inventory.mapper.ProductMapper;
import com.erp.inventory.entity.ProductAuditLog;
import com.erp.inventory.repository.BatchRepository;
import com.erp.inventory.repository.CategoryRepository;
import com.erp.inventory.repository.IngredientRepository;
import com.erp.inventory.repository.MeasurementUnitRepository;
import com.erp.inventory.repository.ProductAuditLogRepository;
import com.erp.inventory.repository.ProductIngredientRepository;
import com.erp.inventory.repository.ProductRepository;
import com.erp.inventory.repository.AtcCodeRepository;
import com.erp.inventory.service.BatchService;
import com.erp.inventory.service.ProductService;
import com.erp.inventory.service.StockLevelService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static com.erp.inventory.service.ProductSpecifications.*;

@Service
@Transactional
public class ProductServiceImpl implements ProductService {

    private final ProductRepository productRepository;
    private final ProductAuditLogRepository productAuditLogRepository;
    private final CategoryRepository categoryRepository;
    private final IngredientRepository ingredientRepository;
    private final ProductIngredientRepository productIngredientRepository;
    private final MeasurementUnitRepository measurementUnitRepository;
    private final BatchRepository batchRepository;
    private final BatchService batchService;
    private final StockLevelService stockLevelService;
    private final ProductMapper productMapper;
    private final AtcCodeRepository atcCodeRepository;

    public ProductServiceImpl(ProductRepository productRepository,
                              ProductAuditLogRepository productAuditLogRepository,
                              CategoryRepository categoryRepository,
                              IngredientRepository ingredientRepository,
                              ProductIngredientRepository productIngredientRepository,
                              MeasurementUnitRepository measurementUnitRepository,
                              BatchRepository batchRepository,
                              BatchService batchService,
                              StockLevelService stockLevelService,
                              ProductMapper productMapper,
                              AtcCodeRepository atcCodeRepository) {
        this.productRepository = productRepository;
        this.productAuditLogRepository = productAuditLogRepository;
        this.categoryRepository = categoryRepository;
        this.ingredientRepository = ingredientRepository;
        this.productIngredientRepository = productIngredientRepository;
        this.measurementUnitRepository = measurementUnitRepository;
        this.batchRepository = batchRepository;
        this.batchService = batchService;
        this.stockLevelService = stockLevelService;
        this.productMapper = productMapper;
        this.atcCodeRepository = atcCodeRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<com.erp.common.dto.LookupDto> findAllLookups() {
        return productRepository.findAllLookups();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ProductDto> searchProducts(String filter, Integer categoryId, Boolean isDrug,
                                           Boolean controlledSubstance, Pageable pageable) {
        Specification<Product> spec = Specification.where(nameOrBarcodeOrSkuContains(filter))
                .and(inCategory(categoryId))
                .and(hasIsDrug(isDrug))
                .and(hasControlledSubstance(controlledSubstance));
        return productRepository.findAll(spec, pageable).map(productMapper::toDto);
    }

    @Override
    public ProductDto createProduct(CreateProductRequest request) {
        Product product = new Product();
        product.setName(request.name());
        product.setBarcode(request.barcode());
        product.setSku(request.sku());
        product.setScientificName(request.scientificName());
        product.setDescription(request.description());
        product.setCost(request.cost());
        product.setSellingPrice(request.sellingPrice());
        product.setIsDrug(request.isDrug());
        product.setControlledSubstance(request.controlledSubstance());
        product.setManufacturer(request.manufacturer());
        if (request.measurementUnitId() != null) {
            MeasurementUnit mu = measurementUnitRepository.findById(request.measurementUnitId())
                    .orElseThrow(() -> new NotFoundException("Measurement unit not found: " + request.measurementUnitId()));
            product.setMeasurementUnit(mu);
        }
        if (request.safetyStockMin() != null) product.setSafetyStockMin(request.safetyStockMin());
        if (request.reorderQuantity() != null) product.setReorderQuantity(request.reorderQuantity());
        if (request.preferredSupplierId() != null) product.setPreferredSupplierId(request.preferredSupplierId());
        if (request.atcId() != null) {
            AtcCode atc = atcCodeRepository.findById(request.atcId())
                    .orElseThrow(() -> new NotFoundException("ATC code not found: " + request.atcId()));
            product.setAtcCode(atc);
        }
        if (request.primaryCategoryId() != null) {
            Category category = categoryRepository.findById(request.primaryCategoryId())
                    .orElseThrow(() -> new NotFoundException("Category not found: " + request.primaryCategoryId()));
            product.setPrimaryCategory(category);
            product.getCategories().add(category); // Add to many-to-many collection as well for backwards compatibility
        }
        Product saved = productRepository.save(product);
        return productMapper.toDto(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public ProductDto getProduct(Integer productId) {
        return productMapper.toDto(findProduct(productId));
    }

    @Override
    @Transactional(readOnly = true)
    public ProductDto getProductByName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Product name is required");
        }
        return productRepository.findFirstByNameIgnoreCase(name.trim())
                .map(productMapper::toDto)
                .orElseThrow(() -> new NotFoundException("Product not found with name: " + name));
    }

    @Override
    @Transactional(readOnly = true)
    public ProductDetailDto getProductDetail(Integer productId) {
        Product product = findProduct(productId);
        List<com.erp.inventory.dto.StockLevelDto> stockPerLocation = stockLevelService.search(productId, null);
        org.springframework.data.domain.Pageable unpaged = org.springframework.data.domain.Pageable.unpaged();
        List<com.erp.inventory.dto.BatchDto> batchSummary = batchService.searchBatches(productId, null, null, null, null, unpaged).getContent();
        Integer primarySupplierId = batchSummary.stream()
                .map(com.erp.inventory.dto.BatchDto::supplierId)
                .filter(java.util.Objects::nonNull)
                .findFirst()
                .orElse(null);
        return new ProductDetailDto(
                productMapper.toDto(product),
                primarySupplierId,
                stockPerLocation,
                batchSummary
        );
    }

    @Override
    public ProductDto updateProduct(Integer productId, UpdateProductRequest request) {
        Product product = findProduct(productId);
        String oldValues = auditValues(product);
        if (request.name() != null) product.setName(request.name());
        if (request.barcode() != null) product.setBarcode(request.barcode());
        if (request.sku() != null) product.setSku(request.sku());
        if (request.scientificName() != null) product.setScientificName(request.scientificName());
        if (request.description() != null) product.setDescription(request.description());
        if (request.cost() != null) product.setCost(request.cost());
        if (request.sellingPrice() != null) product.setSellingPrice(request.sellingPrice());
        if (request.isDrug() != null) product.setIsDrug(request.isDrug());
        if (request.controlledSubstance() != null) product.setControlledSubstance(request.controlledSubstance());
        if (request.manufacturer() != null) product.setManufacturer(request.manufacturer());
        if (request.measurementUnitId() != null) {
            MeasurementUnit mu = measurementUnitRepository.findById(request.measurementUnitId())
                    .orElseThrow(() -> new NotFoundException("Measurement unit not found: " + request.measurementUnitId()));
            product.setMeasurementUnit(mu);
        }
        if (request.safetyStockMin() != null) product.setSafetyStockMin(request.safetyStockMin());
        if (request.reorderQuantity() != null) product.setReorderQuantity(request.reorderQuantity());
        if (request.preferredSupplierId() != null) product.setPreferredSupplierId(request.preferredSupplierId());
        if (request.atcId() != null) {
            AtcCode atc = atcCodeRepository.findById(request.atcId())
                    .orElseThrow(() -> new NotFoundException("ATC code not found: " + request.atcId()));
            product.setAtcCode(atc);
        }
        if (request.primaryCategoryId() != null) {
            Category category = categoryRepository.findById(request.primaryCategoryId())
                    .orElseThrow(() -> new NotFoundException("Category not found: " + request.primaryCategoryId()));
            product.setPrimaryCategory(category);
            product.getCategories().add(category);
        }
        productRepository.flush();
        String newValues = auditValues(product);
        ProductDto dto = productMapper.toDto(product);
        ProductAuditLog log = new ProductAuditLog();
        log.setProductId(productId);
        log.setAction("UPDATE");
        log.setOldValues(oldValues);
        log.setNewValues(newValues);
        log.setUserIdentifier(currentUserIdentifier());
        productAuditLogRepository.save(log);
        return dto;
    }

    private static String auditValues(Product p) {
        return "name=" + p.getName() + ",cost=" + p.getCost() + ",sellingPrice=" + p.getSellingPrice()
                + ",safetyStockMin=" + p.getSafetyStockMin() + ",reorderQuantity=" + p.getReorderQuantity();
    }

    private static String currentUserIdentifier() {
        // Authentication removed from this project — every audit row is
        // attributed to the synthetic "system" user.
        return "system";
    }

    @Override
    public void deleteProduct(Integer productId) {
        Product product = findProduct(productId);
        long batchCount = batchRepository.countByProductId(productId);
        if (batchCount > 0) {
            throw new IllegalStateException(
                    "Cannot delete product. It has " + batchCount + " batch(es). Delete the batches first.");
        }
        productRepository.delete(product);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CategorySummaryDto> getCategories(Integer productId) {
        Product product = findProduct(productId);
        return product.getCategories().stream()
                .map(c -> new CategorySummaryDto(c.getId(), c.getName()))
                .toList();
    }

    @Override
    public void addCategory(Integer productId, Integer categoryId) {
        Product product = findProduct(productId);
        Category category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new NotFoundException("Category not found: " + categoryId));
        product.getCategories().add(category);
    }

    @Override
    public void removeCategory(Integer productId, Integer categoryId) {
        Product product = findProduct(productId);
        boolean removed = product.getCategories().removeIf(c -> c.getId().equals(categoryId));
        if (!removed) throw new NotFoundException("Category not linked to product");
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductIngredientDto> getIngredients(Integer productId) {
        Product product = findProduct(productId);
        return productIngredientRepository.findByProduct_Id(product.getId()).stream()
                .map(pi -> new ProductIngredientDto(
                        pi.getIngredient().getId(),
                        pi.getIngredient().getName(),
                        pi.getAmount()))
                .toList();
    }

    @Override
    public void addOrUpdateIngredient(Integer productId, Integer ingredientId, Integer amount) {
        Product product = findProduct(productId);
        Ingredient ingredient = ingredientRepository.findById(ingredientId)
                .orElseThrow(() -> new NotFoundException("Ingredient not found: " + ingredientId));
        ProductIngredient link = product.getIngredients().stream()
                .filter(pi -> pi.getIngredient().getId().equals(ingredientId))
                .findFirst()
                .orElseGet(() -> {
                    ProductIngredient pi = new ProductIngredient();
                    pi.setProduct(product);
                    pi.setIngredient(ingredient);
                    product.getIngredients().add(pi);
                    return pi;
                });
        link.setAmount(amount);
    }

    @Override
    public void removeIngredient(Integer productId, Integer ingredientId) {
        Product product = findProduct(productId);
        boolean removedFromCollection = product.getIngredients().removeIf(
                pi -> pi.getIngredient().getId().equals(ingredientId));
        productIngredientRepository.deleteByProduct_IdAndIngredient_Id(productId, ingredientId);
        if (!removedFromCollection) throw new NotFoundException("Ingredient not linked to product");
    }

    private Product findProduct(Integer productId) {
        return productRepository.findById(productId)
                .orElseThrow(() -> new NotFoundException("Product not found: " + productId));
    }
}
