package com.erp.purchases.service.procurement;

import com.erp.inventory.entity.*;
import com.erp.inventory.enums.RequestEvent;
import com.erp.inventory.enums.RequestState;
import com.erp.inventory.repository.*;
import com.erp.purchases.entity.*;
import com.erp.purchases.enums.PurchaseOrderStatus;
import com.erp.purchases.repository.*;
import com.erp.purchases.service.po.PurchaseOrderService;
import com.erp.shared.entity.Supplier;
import com.erp.shared.enums.LocationType;
import com.erp.warehouse.domain.*;
import com.erp.warehouse.enums.GoodsReceiptStatus;
import com.erp.warehouse.enums.InspectionStatus;
import com.erp.warehouse.repo.*;
import com.erp.warehouse.service.FulfillmentLifecycleService;
import com.erp.warehouse.service.GoodsReceiptService;
import com.erp.warehouse.service.InspectionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.EntityManager;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
public class EndToEndFulfillmentIntegrationTest {

    @Autowired
    private ProcurementBridgeService procurementBridgeService;

    @Autowired
    private PurchaseOrderService purchaseOrderService;

    @Autowired
    private GoodsReceiptService goodsReceiptService;

    @Autowired
    private InspectionService inspectionService;

    @Autowired
    private FulfillmentLifecycleService fulfillmentLifecycleService;

    @Autowired
    private com.erp.inventory.repository.StockRequestRepository stockRequestRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private LocationRepository locationRepository;

    @Autowired
    private WarehouseRepository warehouseRepository;

    @Autowired
    private SupplierRepository supplierRepository;

    @Autowired
    private PurchaseOrderRepository purchaseOrderRepository;

    @Autowired
    private GoodsReceiptRepository goodsReceiptRepository;

    @Autowired
    private StockTransferRepository stockTransferRepository;

    @Autowired
    private PharmacyInventoryRepository pharmacyInventoryRepository;

    @Autowired
    private WarehouseStockRepository warehouseStockRepository;

    @Autowired
    private InternalReturnRepository internalReturnRepository;

    @Autowired
    private PurchaseReturnRepository purchaseReturnRepository;

    @Autowired
    private EntityManager entityManager;

    private Product product;
    private Location mainWhLocation;
    private Location branchLocation;
    private Warehouse mainWarehouse;
    private Supplier supplier;

    @BeforeEach
    void setUp() {
        // Clean database tables for test safety
        stockRequestRepository.deleteAll();
        goodsReceiptRepository.deleteAll();
        purchaseOrderRepository.deleteAll();
        warehouseRepository.deleteAll();
        locationRepository.deleteAll();
        productRepository.deleteAll();
        supplierRepository.deleteAll();

        // 1. Create product
        product = new Product();
        product.setId(UUID.randomUUID());
        product.setName("Panadol Extra");
        product.setSku("PAN-EXT-100");
        product.setCost(15);
        product.setSellingPrice(25);
        product = productRepository.save(product);

        // 2. Create locations
        mainWhLocation = new Location();
        mainWhLocation.setId(UUID.randomUUID());
        mainWhLocation.setLocationName("Main Warehouse Location");
        mainWhLocation.setLocationType(LocationType.WAREHOUSE);
        mainWhLocation = locationRepository.save(mainWhLocation);

        branchLocation = new Location();
        branchLocation.setId(UUID.randomUUID());
        branchLocation.setLocationName("Branch Pharmacy Location");
        branchLocation.setLocationType(LocationType.BRANCH);
        branchLocation = locationRepository.save(branchLocation);

        // 3. Create Main Warehouse
        mainWarehouse = new Warehouse();
        mainWarehouse.setName("Main Warehouse");
        mainWarehouse.setLocationId(mainWhLocation.getId());
        mainWarehouse.setIsMainWarehouse(true);
        mainWarehouse = warehouseRepository.save(mainWarehouse);

        // 4. Create Supplier
        supplier = new Supplier();
        supplier.setSupplierName("Alpha Pharma Supplier");
        supplier.setSupplierEmail("alpha@pharma.com");
        supplier = supplierRepository.save(supplier);
    }

    @Test
    void testDirectPOProcurementAndFulfillmentFlow() {
        // 1. Branch initiates a StockRequest that goes to NEEDS_PURCHASE state
        com.erp.inventory.entity.StockRequest stockRequest = new com.erp.inventory.entity.StockRequest();
        stockRequest.setId(UUID.randomUUID());
        stockRequest.setProduct(product);
        stockRequest.setRequestedQuantity(50);
        stockRequest.setRequesterLocation(branchLocation);
        stockRequest.setCurrentState(RequestState.NEEDS_PURCHASE);
        stockRequest = stockRequestRepository.save(stockRequest);

        // 2. Direct conversion from StockRequest to PO (supplier decided)
        Long poId = procurementBridgeService.convertStockRequestToPO(
                stockRequest.getId(),
                supplier.getSupplierId(),
                1L
        );

        // Verify StockRequest is updated to ORDERED
        stockRequest = stockRequestRepository.findById(stockRequest.getId()).orElseThrow();
        assertThat(stockRequest.getCurrentState()).isEqualTo(RequestState.ORDERED);
        assertThat(stockRequest.getPoId()).isEqualTo(poId);

        // 3. PO is approved -> automatically creates a GoodsReceipt in PENDING status for the Main Warehouse
        purchaseOrderService.approvePurchaseOrder(poId);

        List<GoodsReceipt> receipts = goodsReceiptRepository.findAll();
        assertThat(receipts).hasSize(1);
        GoodsReceipt gr = receipts.get(0);
        assertThat(gr.getStatus()).isEqualTo(GoodsReceiptStatus.PENDING);
        assertThat(gr.getWarehouse().getId()).isEqualTo(mainWarehouse.getId());

        // 4. Confirm the goods receipt -> moves to BLOCKED status
        goodsReceiptService.confirmReceipt(gr.getId());
        gr = goodsReceiptRepository.findById(gr.getId()).orElseThrow();
        assertThat(gr.getStatus()).isEqualTo(GoodsReceiptStatus.BLOCKED);

        // 5. Inspect the receipt decision = PASSED
        // This must release blocked stock, add available stock to WarehouseStock,
        // automatically trigger a StockTransfer to the branch (since req.requesterLocation != mainWhLocation),
        // and transition StockRequest to SHIPPED.
        inspectionService.inspectReceipt(
                gr.getId(),
                InspectionStatus.PASSED,
                1L,
                "Quality parameters are met perfectly."
        );

        // Verify StockRequest state updated to SHIPPED
        stockRequest = stockRequestRepository.findById(stockRequest.getId()).orElseThrow();
        assertThat(stockRequest.getCurrentState()).isEqualTo(RequestState.SHIPPED);
        assertThat(stockRequest.getStockTransferId()).isNotNull();

        // Verify StockTransfer was created in IN_TRANSIT status
        Long transferId = stockRequest.getStockTransferId();
        StockTransfer transfer = stockTransferRepository.findById(transferId).orElseThrow();
        assertThat(transfer.getStatus()).isEqualTo("IN_TRANSIT");
        assertThat(transfer.getQuantityTransferred()).isEqualTo(50);
        assertThat(transfer.getDestinationInventoryId()).isEqualTo(branchLocation.getId());

        // 6. Branch receives and accepts the dispatch
        // This must add the quantity to PharmacyInventory at branchLocation and set StockRequest to COMPLETED.
        fulfillmentLifecycleService.acceptTransfer(transferId);

        transfer = stockTransferRepository.findById(transferId).orElseThrow();
        assertThat(transfer.getStatus()).isEqualTo("COMPLETED");

        stockRequest = stockRequestRepository.findById(stockRequest.getId()).orElseThrow();
        assertThat(stockRequest.getCurrentState()).isEqualTo(RequestState.COMPLETED);

        // Verify quantity is now in branch PharmacyInventory
        List<PharmacyInventory> branchInv = pharmacyInventoryRepository.findAvailableByProductAndLocationOrderByExpiryAsc(
                product.getId(),
                branchLocation.getId()
        );
        assertThat(branchInv).isNotEmpty();
        assertThat(branchInv.get(0).getQuantity()).isEqualTo(50);
    }

    @Test
    void testFailedInspectionSupplierReturnFlow() {
        // 1. Create StockRequest
        com.erp.inventory.entity.StockRequest stockRequest = new com.erp.inventory.entity.StockRequest();
        stockRequest.setId(UUID.randomUUID());
        stockRequest.setProduct(product);
        stockRequest.setRequestedQuantity(30);
        stockRequest.setRequesterLocation(branchLocation);
        stockRequest.setCurrentState(RequestState.NEEDS_PURCHASE);
        stockRequest = stockRequestRepository.save(stockRequest);

        // 2. Convert to PO
        Long poId = procurementBridgeService.convertStockRequestToPO(
                stockRequest.getId(),
                supplier.getSupplierId(),
                1L
        );

        // 3. Approve PO
        purchaseOrderService.approvePurchaseOrder(poId);

        // 4. Confirm Goods Receipt
        GoodsReceipt gr = goodsReceiptRepository.findAll().get(0);
        goodsReceiptService.confirmReceipt(gr.getId());

        // 5. Inspect the receipt decision = FAILED (rejection)
        // This must create a PurchaseReturn document linked back to PO/Supplier
        inspectionService.inspectReceipt(
                gr.getId(),
                InspectionStatus.FAILED,
                1L,
                "Damaged packaging and broken glass bottles."
        );

        gr = goodsReceiptRepository.findById(gr.getId()).orElseThrow();
        assertThat(gr.getStatus()).isEqualTo(GoodsReceiptStatus.REJECTED);

        // Verify PurchaseReturn was automatically created
        List<PurchaseReturn> returns = purchaseReturnRepository.findAll();
        assertThat(returns).hasSize(1);
        PurchaseReturn pr = returns.get(0);
        assertThat(pr.getPoId()).isEqualTo(poId);
        assertThat(pr.getSupplierId()).isEqualTo(supplier.getSupplierId().intValue());
        assertThat(pr.getReason()).contains("Damaged packaging");
        assertThat(pr.getItems()).hasSize(1);
        assertThat(pr.getItems().get(0).getQuantity()).isEqualTo(30);
    }

    @Test
    void testBranchTransferRejectionMistakeReturnFlow() {
        // 1. Create StockRequest
        com.erp.inventory.entity.StockRequest stockRequest = new com.erp.inventory.entity.StockRequest();
        stockRequest.setId(UUID.randomUUID());
        stockRequest.setProduct(product);
        stockRequest.setRequestedQuantity(20);
        stockRequest.setRequesterLocation(branchLocation);
        stockRequest.setCurrentState(RequestState.NEEDS_PURCHASE);
        stockRequest = stockRequestRepository.save(stockRequest);

        // 2. Convert to PO
        Long poId = procurementBridgeService.convertStockRequestToPO(
                stockRequest.getId(),
                supplier.getSupplierId(),
                1L
        );

        // 3. Approve PO
        purchaseOrderService.approvePurchaseOrder(poId);

        // 4. Confirm Goods Receipt
        GoodsReceipt gr = goodsReceiptRepository.findAll().get(0);
        goodsReceiptService.confirmReceipt(gr.getId());

        // 5. Inspect Passed (Triggers StockTransfer in IN_TRANSIT)
        inspectionService.inspectReceipt(gr.getId(), InspectionStatus.PASSED, 1L, "Looks good.");

        stockRequest = stockRequestRepository.findById(stockRequest.getId()).orElseThrow();
        Long transferId = stockRequest.getStockTransferId();

        // 6. Branch rejects the transfer as a "Mistaken Transfer" (isDefective = false)
        // This must return the quantity to Main WarehouseStock and set StockRequest to REJECTED.
        fulfillmentLifecycleService.rejectTransfer(transferId, false, "Sent the wrong product batch.");

        StockTransfer transfer = stockTransferRepository.findById(transferId).orElseThrow();
        assertThat(transfer.getStatus()).isEqualTo("REJECTED");

        stockRequest = stockRequestRepository.findById(stockRequest.getId()).orElseThrow();
        assertThat(stockRequest.getCurrentState()).isEqualTo(RequestState.REJECTED);

        // Verify InternalReturn record is saved
        List<InternalReturn> internalReturns = internalReturnRepository.findAll();
        assertThat(internalReturns).hasSize(1);
        InternalReturn ir = internalReturns.get(0);
        assertThat(ir.getStockTransferId()).isEqualTo(transferId);
        assertThat(ir.getIsDefective()).isFalse();

        // Verify stock is returned to Main WarehouseStock
        List<WarehouseStock> stocks = warehouseStockRepository.findAll();
        assertThat(stocks).isNotEmpty();
        // Summing quantity since we set up batch upsert
        int totalWhQty = stocks.stream()
                .filter(ws -> ws.getLocation().getId().equals(mainWhLocation.getId()))
                .mapToInt(WarehouseStock::getQuantity)
                .sum();
        assertThat(totalWhQty).isEqualTo(20); // Initial 20 received, then transfer deducted it, then rejection returned it.
    }
}
