package com.erp.warehouse.service;

import com.erp.inventory.entity.Product;
import com.erp.inventory.exception.NotFoundException;
import com.erp.inventory.repository.ProductRepository;
import com.erp.warehouse.domain.InventoryNode;
import com.erp.warehouse.domain.NodeStock;
import com.erp.warehouse.domain.ReorderLevel;
import com.erp.warehouse.domain.StockRequest;
import com.erp.warehouse.domain.Warehouse;
import com.erp.warehouse.enums.StockRequestStatus;
import com.erp.warehouse.repo.InventoryNodeRepository;
import com.erp.warehouse.repo.NodeStockRepository;
import com.erp.warehouse.repo.ReorderLevelRepository;
import com.erp.warehouse.repo.StockRequestRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link StockOrchestrationService}.
 *
 * The service resolves a pending {@link StockRequest} in three tiers:
 * <ol>
 *   <li><b>Tier 1</b> — fulfil from the parent warehouse</li>
 *   <li><b>Tier 2</b> — redirect from a sibling node with surplus above the reorder threshold</li>
 *   <li><b>Tier 3</b> — escalate to a new purchase order via {@link PurchaseRequestService}</li>
 * </ol>
 *
 * Each tier has a distinct terminal status
 * ({@code FULFILLED} / {@code REDIRECTED} / {@code ESCALATED}) and its own
 * side-effects on warehouse stock, node stock, and the movement ledger.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("StockOrchestrationService")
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
    private UUID productId = UUID.randomUUID();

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
        product.setId(productId);
        product.setName("Paracetamol");

        pendingRequest = new StockRequest();
        pendingRequest.setId(100L);
        pendingRequest.setNode(requestingNode);
        pendingRequest.setProduct(product);
        pendingRequest.setRequestedQuantity(20);
        pendingRequest.setStatus(StockRequestStatus.PENDING);
    }

    // helper to build a sibling node under the same warehouse
    private InventoryNode sibling(long id, String name, boolean active) {
        InventoryNode n = new InventoryNode();
        n.setId(id);
        n.setName(name);
        n.setWarehouse(warehouse);
        n.setActive(active);
        return n;
    }

    private NodeStock nodeStock(InventoryNode node, int available) {
        NodeStock ns = new NodeStock();
        ns.setNode(node);
        ns.setProduct(product);
        ns.setAvailableQuantity(available);
        return ns;
    }

    // ════════════════════════════════════════════════════════
    //  Tier 1: Warehouse fulfilment
    // ════════════════════════════════════════════════════════

    @Nested
    @DisplayName("Tier 1 — Fulfil from warehouse")
    class FulfilFromWarehouse {

        @Test
        @DisplayName("fulfils when warehouse has strictly more stock than needed")
        void fulfils_whenWarehouseHasSurplus() {
            when(stockRequestRepository.findById(100L)).thenReturn(Optional.of(pendingRequest));
            when(warehouseInventoryService.getAvailableStock(productId, 1L)).thenReturn(50);
            when(nodeStockRepository.findByNodeIdAndProductId(10L, productId)).thenReturn(Optional.empty());
            when(nodeRepository.findById(10L)).thenReturn(Optional.of(requestingNode));
            when(productRepository.findById(productId)).thenReturn(Optional.of(product));

            service.handleRequest(100L);

            assertThat(pendingRequest.getStatus()).isEqualTo(StockRequestStatus.FULFILLED);
            assertThat(pendingRequest.getResolvedAt()).isNotNull();
            assertThat(pendingRequest.getSourceDescription())
                    .isNotNull()
                    .contains("Main WH");

            verify(warehouseInventoryService).decreaseAvailableStock(productId, 20, 1L);
            verify(movementService).recordMovement(1L, null, productId, 20);
            verify(nodeStockRepository).save(any(NodeStock.class));
            verify(stockRequestRepository).save(pendingRequest);
            verify(purchaseRequestService, never()).createPurchaseRequest(any(UUID.class), anyInt());
        }

        @Test
        @DisplayName("fulfils when warehouse has exactly the needed quantity")
        void fulfils_whenWarehouseExactlyEnough() {
            when(stockRequestRepository.findById(100L)).thenReturn(Optional.of(pendingRequest));
            when(warehouseInventoryService.getAvailableStock(productId, 1L)).thenReturn(20);
            when(nodeStockRepository.findByNodeIdAndProductId(10L, productId)).thenReturn(Optional.empty());
            when(nodeRepository.findById(10L)).thenReturn(Optional.of(requestingNode));
            when(productRepository.findById(productId)).thenReturn(Optional.of(product));

            service.handleRequest(100L);

            assertThat(pendingRequest.getStatus()).isEqualTo(StockRequestStatus.FULFILLED);
            verify(warehouseInventoryService).decreaseAvailableStock(productId, 20, 1L);
        }

        @Test
        @DisplayName("reuses an existing node_stock row instead of creating a new one")
        void reusesExistingNodeStock() {
            NodeStock existing = nodeStock(requestingNode, 5);
            when(stockRequestRepository.findById(100L)).thenReturn(Optional.of(pendingRequest));
            when(warehouseInventoryService.getAvailableStock(productId, 1L)).thenReturn(100);
            when(nodeStockRepository.findByNodeIdAndProductId(10L, productId))
                    .thenReturn(Optional.of(existing));

            service.handleRequest(100L);

            assertThat(existing.getAvailableQuantity())
                    .as("5 pre-existing + 20 added = 25")
                    .isEqualTo(25);
            verify(nodeStockRepository).save(existing);
            verify(nodeRepository, never()).findById(any());
            verify(productRepository, never()).findById(any());
        }

        @Test
        @DisplayName("does not touch warehouse stock or movements when fulfilment skipped")
        void doesNotInteract_whenTierOneFails() {
            when(stockRequestRepository.findById(100L)).thenReturn(Optional.of(pendingRequest));
            when(warehouseInventoryService.getAvailableStock(productId, 1L)).thenReturn(19);
            when(reorderLevelRepository.findByProductId(productId)).thenReturn(Optional.empty());
            when(nodeStockRepository.findByProductIdAndNodeWarehouseId(productId, 1L))
                    .thenReturn(List.of());

            service.handleRequest(100L);

            verify(warehouseInventoryService, never()).decreaseAvailableStock(any(UUID.class), anyInt(), anyLong());
            verify(movementService, never()).recordMovement(anyLong(), any(), any(UUID.class), anyInt());
        }
    }

    // ════════════════════════════════════════════════════════
    //  Tier 2: Sibling redirection
    // ════════════════════════════════════════════════════════

    @Nested
    @DisplayName("Tier 2 — Redirect from sibling node")
    class RedirectFromSibling {

        @Test
        @DisplayName("redirects from a sibling whose surplus exceeds the threshold")
        void redirects_whenSiblingHasSurplus() {
            when(stockRequestRepository.findById(100L)).thenReturn(Optional.of(pendingRequest));
            when(warehouseInventoryService.getAvailableStock(productId, 1L)).thenReturn(5);

            InventoryNode donorNode = sibling(20L, "Branch West", true);
            NodeStock donorStock = nodeStock(donorNode, 100);

            ReorderLevel rl = new ReorderLevel();
            rl.setReorderThreshold(30);
            when(reorderLevelRepository.findByProductId(productId)).thenReturn(Optional.of(rl));
            when(nodeStockRepository.findByProductIdAndNodeWarehouseId(productId, 1L))
                    .thenReturn(List.of(donorStock));

            when(nodeStockRepository.findByNodeIdAndProductId(10L, productId)).thenReturn(Optional.empty());
            when(nodeRepository.findById(10L)).thenReturn(Optional.of(requestingNode));
            when(productRepository.findById(productId)).thenReturn(Optional.of(product));

            service.handleRequest(100L);

            assertThat(pendingRequest.getStatus()).isEqualTo(StockRequestStatus.REDIRECTED);
            assertThat(pendingRequest.getResolvedAt()).isNotNull();
            assertThat(pendingRequest.getSourceDescription()).contains("Branch West");

            assertThat(donorStock.getAvailableQuantity())
                    .as("donor 100 - 20 requested = 80")
                    .isEqualTo(80);
            verify(nodeStockRepository).save(donorStock);
            verify(warehouseInventoryService, never())
                    .decreaseAvailableStock(any(UUID.class), anyInt(), anyLong());
            verify(purchaseRequestService, never()).createPurchaseRequest(any(UUID.class), anyInt());
        }

        @Test
        @DisplayName("picks the donor with the highest AVAILABLE quantity")
        void picksDonorWithMostStock() {
            when(stockRequestRepository.findById(100L)).thenReturn(Optional.of(pendingRequest));
            when(warehouseInventoryService.getAvailableStock(productId, 1L)).thenReturn(0);

            InventoryNode smaller = sibling(20L, "Branch West", true);
            InventoryNode larger = sibling(30L, "Branch North", true);
            NodeStock smallerStock = nodeStock(smaller, 70);
            NodeStock largerStock = nodeStock(larger, 200);

            ReorderLevel rl = new ReorderLevel();
            rl.setReorderThreshold(30);
            when(reorderLevelRepository.findByProductId(productId)).thenReturn(Optional.of(rl));
            when(nodeStockRepository.findByProductIdAndNodeWarehouseId(productId, 1L))
                    .thenReturn(List.of(smallerStock, largerStock));

            when(nodeStockRepository.findByNodeIdAndProductId(10L, productId)).thenReturn(Optional.empty());
            when(nodeRepository.findById(10L)).thenReturn(Optional.of(requestingNode));
            when(productRepository.findById(productId)).thenReturn(Optional.of(product));

            service.handleRequest(100L);

            assertThat(pendingRequest.getStatus()).isEqualTo(StockRequestStatus.REDIRECTED);
            assertThat(pendingRequest.getSourceDescription()).contains("Branch North");
            assertThat(largerStock.getAvailableQuantity()).isEqualTo(180);
            assertThat(smallerStock.getAvailableQuantity())
                    .as("non-chosen donor must not be touched")
                    .isEqualTo(70);
        }

        @Test
        @DisplayName("skips inactive sibling nodes even if they have surplus")
        void skipsInactiveSiblings() {
            when(stockRequestRepository.findById(100L)).thenReturn(Optional.of(pendingRequest));
            when(warehouseInventoryService.getAvailableStock(productId, 1L)).thenReturn(0);

            InventoryNode inactive = sibling(20L, "Branch Inactive", false);
            NodeStock inactiveStock = nodeStock(inactive, 500);

            ReorderLevel rl = new ReorderLevel();
            rl.setReorderThreshold(0);
            when(reorderLevelRepository.findByProductId(productId)).thenReturn(Optional.of(rl));
            when(nodeStockRepository.findByProductIdAndNodeWarehouseId(productId, 1L))
                    .thenReturn(List.of(inactiveStock));

            service.handleRequest(100L);

            assertThat(pendingRequest.getStatus()).isEqualTo(StockRequestStatus.ESCALATED);
            assertThat(inactiveStock.getAvailableQuantity())
                    .as("inactive donor must not be touched")
                    .isEqualTo(500);
            verify(purchaseRequestService).createPurchaseRequest(productId, 20);
        }

        @Test
        @DisplayName("excludes the requesting node from donor candidates")
        void excludesRequestingNodeFromDonors() {
            when(stockRequestRepository.findById(100L)).thenReturn(Optional.of(pendingRequest));
            when(warehouseInventoryService.getAvailableStock(productId, 1L)).thenReturn(0);

            NodeStock selfStock = nodeStock(requestingNode, 500);

            ReorderLevel rl = new ReorderLevel();
            rl.setReorderThreshold(0);
            when(reorderLevelRepository.findByProductId(productId)).thenReturn(Optional.of(rl));
            when(nodeStockRepository.findByProductIdAndNodeWarehouseId(productId, 1L))
                    .thenReturn(List.of(selfStock));

            service.handleRequest(100L);

            assertThat(pendingRequest.getStatus()).isEqualTo(StockRequestStatus.ESCALATED);
            assertThat(selfStock.getAvailableQuantity()).isEqualTo(500);
            verify(purchaseRequestService).createPurchaseRequest(productId, 20);
        }

        @Test
        @DisplayName("escalates when donor surplus would fall below reorder threshold")
        void escalates_whenDonorWouldGoBelowThreshold() {
            when(stockRequestRepository.findById(100L)).thenReturn(Optional.of(pendingRequest));
            when(warehouseInventoryService.getAvailableStock(productId, 1L)).thenReturn(0);

            InventoryNode donorNode = sibling(20L, "Branch West", true);
            NodeStock donorStock = nodeStock(donorNode, 40);

            // 40 available, threshold 30 → usable surplus = 10 < 20 needed
            ReorderLevel rl = new ReorderLevel();
            rl.setReorderThreshold(30);
            when(reorderLevelRepository.findByProductId(productId)).thenReturn(Optional.of(rl));
            when(nodeStockRepository.findByProductIdAndNodeWarehouseId(productId, 1L))
                    .thenReturn(List.of(donorStock));

            service.handleRequest(100L);

            assertThat(pendingRequest.getStatus()).isEqualTo(StockRequestStatus.ESCALATED);
            assertThat(donorStock.getAvailableQuantity())
                    .as("donor stock must remain untouched when it can't safely donate")
                    .isEqualTo(40);
            verify(purchaseRequestService).createPurchaseRequest(productId, 20);
        }

        @Test
        @DisplayName("treats a donor exactly at threshold + need as eligible")
        void donorExactlyAtThresholdPlusNeed_isEligible() {
            when(stockRequestRepository.findById(100L)).thenReturn(Optional.of(pendingRequest));
            when(warehouseInventoryService.getAvailableStock(productId, 1L)).thenReturn(0);

            InventoryNode donorNode = sibling(20L, "Branch West", true);
            // available(50) - threshold(30) = 20, exactly needed
            NodeStock donorStock = nodeStock(donorNode, 50);

            ReorderLevel rl = new ReorderLevel();
            rl.setReorderThreshold(30);
            when(reorderLevelRepository.findByProductId(productId)).thenReturn(Optional.of(rl));
            when(nodeStockRepository.findByProductIdAndNodeWarehouseId(productId, 1L))
                    .thenReturn(List.of(donorStock));

            when(nodeStockRepository.findByNodeIdAndProductId(10L, productId)).thenReturn(Optional.empty());
            when(nodeRepository.findById(10L)).thenReturn(Optional.of(requestingNode));
            when(productRepository.findById(productId)).thenReturn(Optional.of(product));

            service.handleRequest(100L);

            assertThat(pendingRequest.getStatus()).isEqualTo(StockRequestStatus.REDIRECTED);
            assertThat(donorStock.getAvailableQuantity()).isEqualTo(30);
        }
    }

    // ════════════════════════════════════════════════════════
    //  Tier 3: Purchase escalation
    // ════════════════════════════════════════════════════════

    @Nested
    @DisplayName("Tier 3 — Escalate to purchases")
    class EscalateToPurchases {

        @Test
        @DisplayName("escalates when warehouse and network are both empty")
        void escalates_whenNetworkInsufficient() {
            when(stockRequestRepository.findById(100L)).thenReturn(Optional.of(pendingRequest));
            when(warehouseInventoryService.getAvailableStock(productId, 1L)).thenReturn(0);
            when(reorderLevelRepository.findByProductId(productId)).thenReturn(Optional.empty());
            when(nodeStockRepository.findByProductIdAndNodeWarehouseId(productId, 1L))
                    .thenReturn(List.of());

            service.handleRequest(100L);

            assertThat(pendingRequest.getStatus()).isEqualTo(StockRequestStatus.ESCALATED);
            assertThat(pendingRequest.getResolvedAt()).isNotNull();
            assertThat(pendingRequest.getSourceDescription())
                    .as("Arabic: طلب شراء = purchase order")
                    .contains("طلب شراء");

            verify(purchaseRequestService).createPurchaseRequest(productId, 20);
            verify(warehouseInventoryService, never())
                    .decreaseAvailableStock(any(UUID.class), anyInt(), anyLong());
            verify(movementService, never()).recordMovement(anyLong(), any(), any(UUID.class), anyInt());
            verify(stockRequestRepository).save(pendingRequest);
        }

        @Test
        @DisplayName("escalates gracefully when warehouse lookup throws")
        void escalates_whenWarehouseLookupThrows() {
            when(stockRequestRepository.findById(100L)).thenReturn(Optional.of(pendingRequest));
            when(warehouseInventoryService.getAvailableStock(productId, 1L))
                    .thenThrow(new RuntimeException("DB down"));
            when(reorderLevelRepository.findByProductId(productId)).thenReturn(Optional.empty());
            when(nodeStockRepository.findByProductIdAndNodeWarehouseId(productId, 1L))
                    .thenReturn(List.of());

            service.handleRequest(100L);

            assertThat(pendingRequest.getStatus()).isEqualTo(StockRequestStatus.ESCALATED);
            verify(purchaseRequestService).createPurchaseRequest(productId, 20);
        }

        @Test
        @DisplayName("escalates when a sibling exists but no reorder threshold is defined and the sibling cannot spare the qty")
        void escalates_whenNoThresholdAndNoSpareSibling() {
            when(stockRequestRepository.findById(100L)).thenReturn(Optional.of(pendingRequest));
            when(warehouseInventoryService.getAvailableStock(productId, 1L)).thenReturn(0);

            InventoryNode donorNode = sibling(20L, "Branch West", true);
            NodeStock donorStock = nodeStock(donorNode, 10); // less than needed 20

            when(reorderLevelRepository.findByProductId(productId)).thenReturn(Optional.empty());
            when(nodeStockRepository.findByProductIdAndNodeWarehouseId(productId, 1L))
                    .thenReturn(List.of(donorStock));

            service.handleRequest(100L);

            assertThat(pendingRequest.getStatus()).isEqualTo(StockRequestStatus.ESCALATED);
            assertThat(donorStock.getAvailableQuantity()).isEqualTo(10);
            verify(purchaseRequestService).createPurchaseRequest(productId, 20);
        }
    }

    // ════════════════════════════════════════════════════════
    //  Pre-conditions & error paths
    // ════════════════════════════════════════════════════════

    @Nested
    @DisplayName("Pre-conditions")
    class PreConditions {

        @Test
        @DisplayName("throws NotFoundException when the stock request id is unknown")
        void throws_whenRequestNotFound() {
            when(stockRequestRepository.findById(999L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.handleRequest(999L))
                    .isInstanceOf(NotFoundException.class)
                    .hasMessageContaining("999");

            verify(warehouseInventoryService, never()).getAvailableStock(any(UUID.class), anyLong());
            verify(purchaseRequestService, never()).createPurchaseRequest(any(UUID.class), anyInt());
        }

        @Test
        @DisplayName("persists the request with timestamp, status, and source description")
        void persistsRequestWithStamp() {
            when(stockRequestRepository.findById(100L)).thenReturn(Optional.of(pendingRequest));
            when(warehouseInventoryService.getAvailableStock(productId, 1L)).thenReturn(50);
            when(nodeStockRepository.findByNodeIdAndProductId(10L, productId)).thenReturn(Optional.empty());
            when(nodeRepository.findById(10L)).thenReturn(Optional.of(requestingNode));
            when(productRepository.findById(productId)).thenReturn(Optional.of(product));

            service.handleRequest(100L);

            ArgumentCaptor<StockRequest> captor = ArgumentCaptor.forClass(StockRequest.class);
            verify(stockRequestRepository).save(captor.capture());

            StockRequest persisted = captor.getValue();
            assertThat(persisted).isSameAs(pendingRequest);
            assertThat(persisted.getStatus()).isEqualTo(StockRequestStatus.FULFILLED);
            assertThat(persisted.getResolvedAt()).isNotNull();
            assertThat(persisted.getSourceDescription()).isNotBlank();
        }
    }
}
