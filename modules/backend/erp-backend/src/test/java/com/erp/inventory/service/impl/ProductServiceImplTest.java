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

    @Test
    void getProduct_throwsNotFound_whenProductMissing() {
        when(productRepository.findById(999)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.getProduct(999))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("999");
    }

    @Test
    void getProduct_returnsDto_whenFound() {
        Product product = new Product();
        product.setId(1);
        product.setName("Test");
        when(productRepository.findById(1)).thenReturn(Optional.of(product));
        ProductDto dto = new ProductDto(1, "Test", null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, List.of(), List.of(), null, null);
        when(productMapper.toDto(product)).thenReturn(dto);

        ProductDto result = productService.getProduct(1);

        assertThat(result.id()).isEqualTo(1);
        assertThat(result.name()).isEqualTo("Test");
    }

    @Test
    void createProduct_savesAndReturnsDto() {
        CreateProductRequest request = new CreateProductRequest("Aspirin", null, null, null, null, 100, 150, false, false, null, null, null, null, null, 1, null);
        Product saved = new Product();
        saved.setId(1);
        saved.setName("Aspirin");
        when(productRepository.save(any(Product.class))).thenReturn(saved);
        when(productMapper.toDto(saved)).thenReturn(new ProductDto(1, "Aspirin", null, null, null, null, 100, 150, false, false, null, null, null, null, null, null, null, List.of(), List.of(), null, null));

        ProductDto result = productService.createProduct(request);

        assertThat(result.name()).isEqualTo("Aspirin");
        verify(productRepository).save(any(Product.class));
    }

    @Test
    void deleteProduct_throwsWhenProductHasBatches() {
        when(productRepository.findById(1)).thenReturn(Optional.of(new Product()));
        when(batchRepository.countByProductId(1)).thenReturn(2L);

        assertThatThrownBy(() -> productService.deleteProduct(1))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("batch");
    }

    @Test
    void deleteProduct_deletes_whenNoBatches() {
        Product product = new Product();
        product.setId(1);
        when(productRepository.findById(1)).thenReturn(Optional.of(product));
        when(batchRepository.countByProductId(1)).thenReturn(0L);

        productService.deleteProduct(1);

        verify(productRepository).delete(product);
    }
}
