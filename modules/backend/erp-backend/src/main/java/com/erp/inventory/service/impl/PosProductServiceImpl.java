package com.erp.inventory.service.impl;

import com.erp.inventory.dto.PosProductResponseDTO;
import com.erp.inventory.repository.PosProductRepository;
import com.erp.inventory.repository.PosProductStockProjection;
import com.erp.inventory.service.PosProductService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PosProductServiceImpl implements PosProductService {

    private final PosProductRepository posProductRepository;

    @Override
    public Page<PosProductResponseDTO> searchProducts(String query, Pageable pageable) {
        if (query != null && !query.isBlank()) {
            String trimmed = query.trim();

            var barcodeHit = posProductRepository.findInStockByBarcode(trimmed);
            if (barcodeHit.isPresent()) {
                return new PageImpl<>(List.of(toDto(barcodeHit.get())), pageable, 1);
            }
            return posProductRepository
                    .searchInStockByName("%" + trimmed + "%", pageable)
                    .map(this::toDto);
        }

        Page<PosProductResponseDTO> recentlySold = posProductRepository
                .findRecentlySoldInStock(pageable)
                .map(this::toDto);
        if (!recentlySold.isEmpty()) {
            return recentlySold;
        }
        return posProductRepository.findAllInStock(pageable).map(this::toDto);
    }

    private PosProductResponseDTO toDto(PosProductStockProjection projection) {
        return new PosProductResponseDTO(
                projection.getProductId(),
                projection.getName(),
                projection.getBarcode(),
                projection.getSellingPrice(),
                projection.getAvailableStock() != null ? projection.getAvailableStock() : 0
        );
    }
}
