package com.erp.inventory.service.impl;

import com.erp.inventory.dto.CreateReplenishmentRequest;
import com.erp.inventory.dto.LowStockProductDto;
import com.erp.inventory.dto.ReplenishmentRequestDto;
import com.erp.inventory.exception.ConflictException;
import com.erp.inventory.exception.NotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@SuppressWarnings("null")
class LowStockServiceImplTest {

    @Mock
    private JdbcTemplate jdbcTemplate;

    @InjectMocks
    private LowStockServiceImpl lowStockService;

    @Test
    @SuppressWarnings("unchecked")
    void getLowStockProducts_returnsListFromQuery() {
        List<LowStockProductDto> expected = List.of(
                new LowStockProductDto(1, "P1", "SKU1", 10, "Cat", 20, "Loc", 5, 10, 15, null, null, false));
        when(jdbcTemplate.query(anyString(), any(org.springframework.jdbc.core.RowMapper.class), any(Object[].class)))
                .thenReturn(expected);

        List<LowStockProductDto> result = lowStockService.getLowStockProducts(null, null, null);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).productId()).isEqualTo(1);
    }

    @Test
    void createReplenishmentRequest_throwsNotFound_whenProductMissing() {
        when(jdbcTemplate.queryForObject(eq("SELECT COUNT(*) FROM products WHERE product_id = ?"), eq(Integer.class), eq(1)))
                .thenReturn(0);

        assertThatThrownBy(() -> lowStockService.createReplenishmentRequest(
                new CreateReplenishmentRequest(1, 50, null, null, null)))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("1");
    }

    @Test
    void createReplenishmentRequest_throwsConflict_whenOpenRequestExists() {
        when(jdbcTemplate.queryForObject(eq("SELECT COUNT(*) FROM products WHERE product_id = ?"), eq(Integer.class), eq(1)))
                .thenReturn(1);
        when(jdbcTemplate.queryForObject(anyString(), eq(Integer.class), eq(1), isNull(), isNull())).thenReturn(1);

        assertThatThrownBy(() -> lowStockService.createReplenishmentRequest(
                new CreateReplenishmentRequest(1, 50, null, null, null)))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("open replenishment");
    }

    @Test
    @SuppressWarnings("unchecked")
    void getReplenishmentRequest_returnsDto() {
        ReplenishmentRequestDto dto = new ReplenishmentRequestDto(
                1L, 10, "P", 20, "Loc", null, null, 30, "OPEN", LocalDate.now());
        when(jdbcTemplate.queryForObject(anyString(), any(org.springframework.jdbc.core.RowMapper.class), eq(1L)))
                .thenReturn(dto);

        ReplenishmentRequestDto result = lowStockService.getReplenishmentRequest(1L);

        assertThat(result.id()).isEqualTo(1L);
        assertThat(result.productId()).isEqualTo(10);
    }

    @Test
    void hasOpenRequest_returnsTrueWhenCountPositive() {
        when(jdbcTemplate.queryForObject(anyString(), eq(Integer.class), eq(1), isNull(), isNull())).thenReturn(1);

        assertThat(lowStockService.hasOpenRequest(1, null)).isTrue();
    }

    @Test
    void hasOpenRequest_returnsFalseWhenCountZero() {
        when(jdbcTemplate.queryForObject(anyString(), eq(Integer.class), eq(1), isNull(), isNull())).thenReturn(0);

        assertThat(lowStockService.hasOpenRequest(1, null)).isFalse();
    }
}
