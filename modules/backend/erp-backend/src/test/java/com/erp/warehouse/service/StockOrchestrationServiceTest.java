package com.erp.warehouse.service;

import com.erp.inventory.entity.Product;
import com.erp.inventory.repository.ProductRepository;
import com.erp.warehouse.domain.*;
import com.erp.warehouse.enums.StockRequestStatus;
import com.erp.warehouse.repo.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StockOrchestrationServiceTest {

    @Mock private StockRequestRepository stockRequestRepository;
    @Mock private NodeStockRepository nodeStockRepository;
    @Mock private InventoryNodeRepository nodeRepository;
    @Mock private ProductRepository productRepository;
    @Mock private ReorderLevelRepository reorderLevelRepository;
    @Mock private WarehouseInventoryService warehouseInventoryService;
    @Mock private MovementService movementService;
    @Mock private PurchaseRequestService purchaseRequestService;

    @InjectMocks private StockOrchestrationService service;

    private Warehouse warehouse;
    private InventoryNode requestingNode;
    private Product product;
    private StockRequest pendingRequest;

    @BeforeEach
    void setUp() {
        warehouse = new Warehouse();
        warehouse.setId(1L);
        warehouse.setName("Main WH");

        requestingNode = new InventoryNode();
        requestingNode.setId(10L);
        requestingNode.setName("Branch East");
        requestingNode.setWarehouse(warehouse);
        requestingNode.setActive(true);

        product = new Product();
        product.setId(42);
        product.setName("Paracetamol");

        pendingRequest = new StockRequest();
        pendingRequest.setId(100L);
        pendingRequest.setNode(requestingNode);
        pendingRequest.setProduct(product);
        pendingRequest.setRequestedQuantity(20);
        pendingRequest.setStatus(StockRequestStatus.PENDING);
    }

    // ════════════════════════════════════════════════════════
    //  Step 1: Fulfill from warehouse
    // ════════════════════════════════════════════════════════

    @Nested
    @DisplayName("Fulfill from warehouse")
    class FulfillFromWarehouse {

        @Test
        @DisplayName("should fulfill when warehouse has sufficient stock")
        void shouldFulfill_whenWarehouseStockSufficient() {
            when(stockRequestRepository.findById(100L)).thenReturn(Optional.of(pendingRequest));
            when(warehouseInventoryService.getAvailableStock(42, 1L)).thenReturn(50);
            when(nodeStockRepository.findByNodeIdAndProductId(10L, 42)).thenReturn(Optional.empty());
            when(nodeRepository.findById(10L)).thenReturn(Optional.of(requestingNode));
            when(productRepository.findById(42)).thenReturn(Optional.of(product));

            service.handleRequest(100L);

            assertEquals(StockRequestStatus.FULFILLED, pendingRequest.getStatus());
            assertNotNull(pendingRequest.getResolvedAt());
            assertTrue(pendingRequest.getSourceDescription().contains("المستودع"));

            verify(warehouseInventoryService).decreaseAvailableStock(42, 20, 1L);
            verify(nodeStockRepository).save(any(NodeStock.class));
            verify(movementService).recordMovement(1L, null, 42, 20);
            verify(stockRequestRepository).save(pendingRequest);
            verify(purchaseRequestService, never()).createPurchaseRequest(anyInt(), anyInt());
        }
    }

    // ════════════════════════════════════════════════════════
    //  Step 2: Redirect from sibling node
    // ════════════════════════════════════════════════════════

    @Nested
    @DisplayName("Redirect from sibling node")
    class RedirectFromSibling {

        @Test
        @DisplayName("should redirect when sibling has surplus")
        void shouldRedirect_whenSiblingHasSurplus() {
            when(stockRequestRepository.findById(100L)).thenReturn(Optional.of(pendingRequest));
            when(warehouseInventoryService.getAvailableStock(42, 1L)).thenReturn(5);

            InventoryNode donorNode = new InventoryNode();
            donorNode.setId(20L);
            donorNode.setName("Branch West");
            donorNode.setWarehouse(warehouse);
            donorNode.setActive(true);

            NodeStock donorStock = new NodeStock();
            donorStock.setId(1L);
            donorStock.setNode(donorNode);
            donorStock.setProduct(product);
            donorStock.setAvailableQuantity(100);

            ReorderLevel rl = new ReorderLevel();
            rl.setReorderThreshold(30);
            when(reorderLevelRepository.findByProductId(42)).thenReturn(Optional.of(rl));
            when(nodeStockRepository.findByProductIdAndNodeWarehouseId(42, 1L))
                    .thenReturn(List.of(donorStock));

            when(nodeStockRepository.findByNodeIdAndProductId(10L, 42)).thenReturn(Optional.empty());
            when(nodeRepository.findById(10L)).thenReturn(Optional.of(requestingNode));
            when(productRepository.findById(42)).thenReturn(Optional.of(product));

            service.handleRequest(100L);

            assertEquals(StockRequestStatus.REDIRECTED, pendingRequest.getStatus());
            assertNotNull(pendingRequest.getResolvedAt());
            assertTrue(pendingRequest.getSourceDescription().contains("فرع"));

            assertEquals(80, donorStock.getAvailableQuantity());
            verify(nodeStockRepository).save(donorStock);
            verify(purchaseRequestService, never()).createPurchaseRequest(anyInt(), anyInt());
            verify(warehouseInventoryService, never()).decreaseAvailableStock(anyInt(), anyInt(), anyLong());
        }

        @Test
        @DisplayName("should not redirect from node that would go below threshold")
        void shouldNotRedirect_whenDonorWouldGoBelowThreshold() {
            when(stockRequestRepository.findById(100L)).thenReturn(Optional.of(pendingRequest));
            when(warehouseInventoryService.getAvailableStock(42, 1L)).thenReturn(0);

            InventoryNode donorNode = new InventoryNode();
            donorNode.setId(20L);
            donorNode.setName("Branch West");
            donorNode.setWarehouse(warehouse);
            donorNode.setActive(true);

            NodeStock donorStock = new NodeStock();
            donorStock.setNode(donorNode);
            donorStock.setProduct(product);
            donorStock.setAvailableQuantity(40);

            ReorderLevel rl = new ReorderLevel();
            rl.setReorderThreshold(30);
            when(reorderLevelRepository.findByProductId(42)).thenReturn(Optional.of(rl));
            when(nodeStockRepository.findByProductIdAndNodeWarehouseId(42, 1L))
                    .thenReturn(List.of(donorStock));

            service.handleRequest(100L);

            assertEquals(StockRequestStatus.ESCALATED, pendingRequest.getStatus());
            verify(purchaseRequestService).createPurchaseRequest(42, 20);
        }
    }

    // ════════════════════════════════════════════════════════
    //  Step 3: Escalate to purchases
    // ════════════════════════════════════════════════════════

    @Nested
    @DisplayName("Escalate to purchases")
    class EscalateToPurchases {

        @Test
        @DisplayName("should escalate when entire network insufficient")
        void shouldEscalate_whenNetworkInsufficient() {
            when(stockRequestRepository.findById(100L)).thenReturn(Optional.of(pendingRequest));
            when(warehouseInventoryService.getAvailableStock(42, 1L)).thenReturn(0);
            when(reorderLevelRepository.findByProductId(42)).thenReturn(Optional.empty());
            when(nodeStockRepository.findByProductIdAndNodeWarehouseId(42, 1L))
                    .thenReturn(List.of());

            service.handleRequest(100L);

            assertEquals(StockRequestStatus.ESCALATED, pendingRequest.getStatus());
            assertNotNull(pendingRequest.getResolvedAt());
            assertTrue(pendingRequest.getSourceDescription().contains("طلب شراء"));

            verify(purchaseRequestService).createPurchaseRequest(42, 20);
            verify(warehouseInventoryService, never()).decreaseAvailableStock(anyInt(), anyInt(), anyLong());
            verify(stockRequestRepository).save(pendingRequest);
        }

        @Test
        @DisplayName("should escalate when warehouse throws exception")
        void shouldEscalate_whenWarehouseThrows() {
            when(stockRequestRepository.findById(100L)).thenReturn(Optional.of(pendingRequest));
            when(warehouseInventoryService.getAvailableStock(42, 1L))
                    .thenThrow(new RuntimeException("DB error"));
            when(reorderLevelRepository.findByProductId(42)).thenReturn(Optional.empty());
            when(nodeStockRepository.findByProductIdAndNodeWarehouseId(42, 1L))
                    .thenReturn(List.of());

            service.handleRequest(100L);

            assertEquals(StockRequestStatus.ESCALATED, pendingRequest.getStatus());
            verify(purchaseRequestService).createPurchaseRequest(42, 20);
        }
    }
}
