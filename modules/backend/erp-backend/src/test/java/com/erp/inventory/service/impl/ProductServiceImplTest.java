package com.erp.inventory.service.impl;

import com.erp.inventory.dto.AtcCodeDto;
import com.erp.inventory.dto.CreateProductRequest;
import com.erp.inventory.dto.ProductDetailDto;
import com.erp.inventory.dto.ProductDto;
import com.erp.inventory.dto.StockLevelDto;
import com.erp.inventory.entity.AtcCode;
import com.erp.inventory.entity.Product;
import com.erp.inventory.service.BatchService;
import com.erp.inventory.service.StockLevelService;
import com.erp.inventory.exception.NotFoundException;
import com.erp.inventory.mapper.ProductMapper;
import com.erp.inventory.repository.AtcCodeRepository;
import com.erp.inventory.repository.BatchRepository;
import com.erp.inventory.repository.CategoryRepository;
import com.erp.inventory.repository.IngredientRepository;
import com.erp.inventory.repository.MeasurementUnitRepository;
import com.erp.inventory.repository.ProductIngredientRepository;
import com.erp.inventory.repository.ProductRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductServiceImplTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private IngredientRepository ingredientRepository;

    @Mock
    private ProductIngredientRepository productIngredientRepository;

    @Mock
    private MeasurementUnitRepository measurementUnitRepository;

    @Mock
    private BatchRepository batchRepository;

    @Mock
    private ProductMapper productMapper;

    @Mock
    private AtcCodeRepository atcCodeRepository;

    @InjectMocks
    private ProductServiceImpl productService;

    private UUID productId = UUID.randomUUID();
    private UUID missingId = UUID.randomUUID();

    @Test
    void getProduct_throwsNotFound_whenProductMissing() {
        when(productRepository.findById(missingId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.getProduct(missingId))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining(missingId.toString());
    }

    @Test
    void getProduct_returnsDto_whenFound() {
        Product product = new Product();
        product.setId(productId);
        product.setName("Test");
        when(productRepository.findById(productId)).thenReturn(Optional.of(product));
        ProductDto dto = new ProductDto(productId, "Test", null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, List.of(), List.of(), null, null);
        when(productMapper.toDto(product)).thenReturn(dto);

        ProductDto result = productService.getProduct(productId);

        assertThat(result.id()).isEqualTo(productId);
        assertThat(result.name()).isEqualTo("Test");
    }

    @Test
    void createProduct_savesAndReturnsDto() {
        CreateProductRequest request = new CreateProductRequest("Aspirin", null, null, null, null, 100, 150, false, false, null, null, null, null, null, null, null);
        Product saved = new Product();
        saved.setId(productId);
        saved.setName("Aspirin");
        when(productRepository.save(any(Product.class))).thenReturn(saved);
        when(productMapper.toDto(saved)).thenReturn(new ProductDto(productId, "Aspirin", null, null, null, null, 100, 150, false, false, null, null, null, null, null, null, null, List.of(), List.of(), null, null));

        ProductDto result = productService.createProduct(request);

        assertThat(result.name()).isEqualTo("Aspirin");
        verify(productRepository).save(any(Product.class));
    }

    @Test
    void deleteProduct_throwsWhenProductHasBatches() {
        when(productRepository.findById(productId)).thenReturn(Optional.of(new Product()));
        when(batchRepository.countByProductId(productId)).thenReturn(2L);

        assertThatThrownBy(() -> productService.deleteProduct(productId))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("batch");
    }

    @Test
    void deleteProduct_deletes_whenNoBatches() {
        Product product = new Product();
        product.setId(productId);
        when(productRepository.findById(productId)).thenReturn(Optional.of(product));
        when(batchRepository.countByProductId(productId)).thenReturn(0L);

        productService.deleteProduct(productId);

        verify(productRepository).delete(product);
    }
}
