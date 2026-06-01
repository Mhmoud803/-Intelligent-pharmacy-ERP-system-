package com.erp.purchases.service.rfq;

import com.erp.purchases.dto.rfq.PODTO;
import com.erp.purchases.entity.PurchaseOrder;
import com.erp.purchases.entity.RFQ;
import com.erp.purchases.entity.RFQItem;
import com.erp.purchases.entity.RFQQuotation;
import com.erp.purchases.entity.RFQQuotationItem;
import com.erp.shared.enums.RFQStatus;
import com.erp.purchases.repository.PurchaseOrderItemRepository;
import com.erp.purchases.repository.PurchaseOrderRepository;
import com.erp.purchases.repository.RFQItemRepository;
import com.erp.purchases.repository.RFQQuotationRepository;
import com.erp.purchases.repository.RFQRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class RFQServiceConversionTest {

    @Mock
    private RFQRepository rfqRepository;

    @Mock
    private RFQItemRepository rfqItemRepository;

    @Mock
    private RFQQuotationRepository rfqQuotationRepository;

    @Mock
    private PurchaseOrderRepository purchaseOrderRepository;

    @Mock
    private PurchaseOrderItemRepository purchaseOrderItemRepository;

    @InjectMocks
    private RFQService rfqService;

    @Test
    void shouldSuccessfullyConvertQuotationToPOWithCorrectItemPrices() {
        // Arrange
        Long rfqId = 1L;
        Long newPoId = 100L;
        UUID productId = UUID.randomUUID();

        RFQ rfq = new RFQ();
        rfq.setRfqId(rfqId);
        rfq.setStatus(RFQStatus.DRAFT);
        rfq.setUserId(99L);

        RFQItem rfqItem = new RFQItem();
        rfqItem.setProductId(productId);
        rfqItem.setQty(10);

        RFQQuotation quotation = new RFQQuotation();
        quotation.setSupplierId(5);
        quotation.setGrandTotal(new BigDecimal("1500.00"));

        RFQQuotationItem quotationItem = new RFQQuotationItem();
        quotationItem.setProductId(productId);
        quotationItem.setQuantity(10);
        quotationItem.setUnitPrice(new BigDecimal("150.00"));
        quotationItem.setTotalPrice(new BigDecimal("1500.00"));
        
        quotation.setItems(List.of(quotationItem));

        when(rfqRepository.findById(rfqId)).thenReturn(Optional.of(rfq));
        when(rfqItemRepository.findByRfq_RfqId(rfqId)).thenReturn(List.of(rfqItem));
        when(rfqQuotationRepository.findByRfq_RfqId(rfqId)).thenReturn(List.of(quotation));
        when(purchaseOrderRepository.getLastInsertedId()).thenReturn(newPoId);

        PurchaseOrder dummyPO = new PurchaseOrder();
        dummyPO.setPoId(newPoId);
        when(purchaseOrderRepository.findById(newPoId)).thenReturn(Optional.of(dummyPO));

        // Act
        rfqService.convertRFQToPO(rfqId);

        // Assert
        ArgumentCaptor<Integer> unitPriceCaptor = ArgumentCaptor.forClass(Integer.class);
        verify(purchaseOrderItemRepository, times(1)).insertItem(
                eq(newPoId),
                eq(productId),
                unitPriceCaptor.capture(),
                eq(10),
                any(BigDecimal.class)
        );

        assertEquals(150, unitPriceCaptor.getValue(), "Unit price should be correctly mapped");
    }

    @Test
    void shouldThrowExceptionWhenConvertingQuotationWithNoItems() {
        // Arrange
        Long rfqId = 1L;
        RFQ rfq = new RFQ();
        rfq.setRfqId(rfqId);
        rfq.setStatus(RFQStatus.DRAFT);

        RFQItem rfqItem = new RFQItem();
        rfqItem.setProductId(UUID.randomUUID());
        rfqItem.setQty(10);

        RFQQuotation quotation = new RFQQuotation();
        quotation.setSupplierId(5);
        quotation.setGrandTotal(new BigDecimal("1500.00"));
        // No items in quotation!
        quotation.setItems(List.of());

        when(rfqRepository.findById(rfqId)).thenReturn(Optional.of(rfq));
        when(rfqItemRepository.findByRfq_RfqId(rfqId)).thenReturn(List.of(rfqItem));
        when(rfqQuotationRepository.findByRfq_RfqId(rfqId)).thenReturn(List.of(quotation));

        // Act & Assert
        IllegalStateException exception = assertThrows(IllegalStateException.class, () -> {
            rfqService.convertRFQToPO(rfqId);
        });

        assertEquals("لا يمكن تحويل العرض إلى أمر شراء: عرض السعر لا يحتوي على أصناف", exception.getMessage());
        
        // Verify PO was never created
        verify(purchaseOrderRepository, never()).insertPO(any(), any(), any(), any(), any(), any(), any(), any());
    }
}
