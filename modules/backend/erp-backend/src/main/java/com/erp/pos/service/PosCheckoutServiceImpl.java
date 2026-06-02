package com.erp.pos.service;

import com.erp.inventory.entity.Location;
import com.erp.inventory.entity.Product;
import com.erp.inventory.entity.SaleTransaction;
import com.erp.inventory.entity.SaleTransactionItem;
import com.erp.inventory.enums.PaymentMethod;
import com.erp.inventory.enums.SaleStatus;
import com.erp.inventory.exception.NotFoundException;
import com.erp.inventory.repository.LocationRepository;
import com.erp.inventory.repository.ProductRepository;
import com.erp.inventory.repository.SaleTransactionRepository;
import com.erp.odoo.model.Receipt;
import com.erp.odoo.model.ReceiptLine;
import com.erp.odoo.service.OdooPosSyncService;
import com.erp.pos.dto.CartDTO;
import com.erp.pos.dto.CartItemDTO;
import com.erp.pos.dto.ReceiptResponseDTO;
import com.erp.pos.dto.PosInvoiceDTO;
import com.erp.pos.dto.PosInvoiceItemDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class PosCheckoutServiceImpl implements PosCheckoutService {

    private final SaleTransactionRepository saleTransactionRepository;
    private final ProductRepository productRepository;
    private final LocationRepository locationRepository;
    private final InventoryIntegrationService inventoryIntegrationService;
    private final OdooPosSyncService odooPosSyncService;

    @Override
    public ReceiptResponseDTO checkout(CartDTO cart) {
        Location location = resolveCheckoutLocation(cart);

        List<CheckoutDeduction> deductions = inventoryIntegrationService.deductForCheckout(
                cart.items(), location.getId());

        Map<UUID, CheckoutDeduction> deductionByProduct = deductions.stream()
                .collect(Collectors.toMap(CheckoutDeduction::productId, Function.identity()));

        SaleTransaction sale = buildSale(cart, location, deductionByProduct);
        SaleTransaction saved = saleTransactionRepository.save(sale);

        odooPosSyncService.syncReceiptToOdoo(toOdooReceipt(saved));

        return new ReceiptResponseDTO(
                saved.getId(),
                saved.getNetAmount(),
                saved.getTransactionTimestamp()
        );
    }

    private SaleTransaction buildSale(
            CartDTO cart,
            Location location,
            Map<UUID, CheckoutDeduction> deductionByProduct) {

        SaleTransaction sale = new SaleTransaction();
        sale.setLocation(location);
        sale.setPaymentMethod(mapPaymentMethod(cart.paymentMethod()));
        sale.setStatus(SaleStatus.COMPLETED);

        BigDecimal total = BigDecimal.ZERO;
        List<SaleTransactionItem> lineItems = new ArrayList<>();

        for (CartItemDTO cartItem : cart.items()) {
            Product product = productRepository.findById(cartItem.productId())
                    .orElseThrow(() -> new NotFoundException("Product not found: " + cartItem.productId()));

            CheckoutDeduction deduction = deductionByProduct.get(cartItem.productId());

            BigDecimal unitPrice = product.getSellingPrice() != null
                    ? BigDecimal.valueOf(product.getSellingPrice())
                    : BigDecimal.ZERO;
            BigDecimal lineTotal = unitPrice.multiply(BigDecimal.valueOf(cartItem.quantity()));

            SaleTransactionItem line = new SaleTransactionItem();
            line.setSaleTransaction(sale);
            line.setProduct(product);
            line.setBatchId(deduction != null ? deduction.primaryBatchId() : null);
            line.setQuantitySold(cartItem.quantity());
            line.setUnitPrice(unitPrice);
            line.setLineTotal(lineTotal);
            lineItems.add(line);

            total = total.add(lineTotal);
        }

        sale.setTotalAmount(total);
        sale.setNetAmount(total);
        sale.setDiscount(BigDecimal.ZERO);
        sale.getItems().addAll(lineItems);
        return sale;
    }

    private Receipt toOdooReceipt(SaleTransaction saved) {
        List<ReceiptLine> lines = new ArrayList<>();
        for (SaleTransactionItem item : saved.getItems()) {
            Product product = item.getProduct();
            int odooProductId = product.getOdooProductId() != null ? product.getOdooProductId() : 0;
            lines.add(ReceiptLine.builder()
                    .odooProductId(odooProductId)
                    .qty(BigDecimal.valueOf(item.getQuantitySold()))
                    .priceUnit(item.getUnitPrice())
                    .priceSubtotal(item.getLineTotal())
                    .build());
        }
        return Receipt.builder()
                .localSaleId(saved.getId())
                .amountTotal(saved.getNetAmount())
                .lines(lines)
                .build();
    }

    private Location resolveCheckoutLocation(CartDTO cart) {
        if (cart.locationId() != null) {
            return locationRepository.findById(cart.locationId())
                    .orElseThrow(() -> new NotFoundException("Location not found: " + cart.locationId()));
        }
        return locationRepository.findAll().stream()
                .sorted(java.util.Comparator.comparing(Location::getId))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "No inventory location configured for POS checkout"));
    }

    private static PaymentMethod mapPaymentMethod(String paymentMethod) {
        return switch (paymentMethod.toUpperCase()) {
            case "CASH" -> PaymentMethod.CASH;
            case "CARD" -> PaymentMethod.CREDIT_CARD;
            default -> throw new IllegalArgumentException("Unsupported payment method: " + paymentMethod);
        };
    }

    @Override
    public List<PosInvoiceDTO> getAllInvoices(UUID locationId) {
        return saleTransactionRepository.findByLocationId(locationId).stream()
                .sorted((a, b) -> b.getTransactionTimestamp().compareTo(a.getTransactionTimestamp()))
                .map(sale -> {
                    List<PosInvoiceItemDTO> items = sale.getItems().stream()
                            .map(item -> new PosInvoiceItemDTO(
                                    item.getId(),
                                    item.getProduct() != null ? item.getProduct().getId() : null,
                                    item.getProduct() != null ? item.getProduct().getName() : "Unknown Product",
                                    item.getQuantitySold(),
                                    item.getUnitPrice(),
                                    item.getDiscount(),
                                    item.getLineTotal()
                            ))
                            .toList();

                    return new PosInvoiceDTO(
                            sale.getId(),
                            sale.getLocation() != null ? sale.getLocation().getLocationName() : "Unknown Location",
                            sale.getPaymentMethod() != null ? sale.getPaymentMethod().name() : "CASH",
                            sale.getStatus() != null ? sale.getStatus().name() : "COMPLETED",
                            sale.getTotalAmount(),
                            sale.getDiscount(),
                            sale.getNetAmount(),
                            sale.getTransactionTimestamp(),
                            items
                    );
                })
                .toList();
    }
}
