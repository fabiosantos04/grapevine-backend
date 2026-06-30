package com.grapevine.backend.inventory;

import com.grapevine.backend.inventory.dto.AdjustStockRequest;
import com.grapevine.backend.inventory.dto.InventoryAdjustmentResponse;
import com.grapevine.backend.product.Product;
import com.grapevine.backend.product.ProductRepository;
import com.grapevine.backend.warehouse.Warehouse;
import com.grapevine.backend.warehouse.WarehouseRepository;
import com.grapevine.backend.warehouse_stock.WarehouseStock;
import com.grapevine.backend.warehouse_stock.WarehouseStockRepository;
import com.grapevine.backend.warehouse_stock.WarehouseStockResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InventoryServiceTest {

    @Mock
    private InventoryAdjustmentRepository adjustmentRepository;
    @Mock
    private ProductRepository productRepository;
    @Mock
    private WarehouseRepository warehouseRepository;
    @Mock
    private WarehouseStockRepository warehouseStockRepository;

    @InjectMocks
    private InventoryService inventoryService;

    private Product mockProduct;
    private Warehouse mockWarehouse;

    @BeforeEach
    void setUp() {
        mockProduct = Product.builder()
                .id(1L)
                .name("Malbec Reserva")
                .price(new BigDecimal("89.90"))
                .stock(100)
                .active(true)
                .build();

        mockWarehouse = Warehouse.builder()
                .id(1L)
                .name("Almacén Central")
                .active(true)
                .build();
    }

    // --- FIND ALL ---

    @Test
    void findAll_retornaListaDeAjustes() {
        InventoryAdjustment adjustment = InventoryAdjustment.builder()
                .id(1L)
                .product(mockProduct)
                .warehouse(mockWarehouse)
                .previousStock(100)
                .newStock(80)
                .reason("Merma")
                .createdAt(LocalDateTime.now())
                .build();

        when(adjustmentRepository.findAll()).thenReturn(List.of(adjustment));

        List<InventoryAdjustmentResponse> result = inventoryService.findAll();

        assertEquals(1, result.size());
        assertEquals("Malbec Reserva", result.get(0).getProductName());
        assertEquals("Almacén Central", result.get(0).getWarehouseName());
        assertEquals(100, result.get(0).getPreviousStock());
        assertEquals(80, result.get(0).getNewStock());
    }

    @Test
    void findAll_sinAjustes_retornaListaVacia() {
        when(adjustmentRepository.findAll()).thenReturn(List.of());

        assertTrue(inventoryService.findAll().isEmpty());
    }

    // --- FIND BY WAREHOUSE ---

    @Test
    void findByWarehouse_almacenExiste_retornaAjustesFiltrados() {
        InventoryAdjustment adjustment = InventoryAdjustment.builder()
                .id(1L)
                .product(mockProduct)
                .warehouse(mockWarehouse)
                .previousStock(50)
                .newStock(30)
                .reason("Inventario")
                .createdAt(LocalDateTime.now())
                .build();

        when(warehouseRepository.findById(1L)).thenReturn(Optional.of(mockWarehouse));
        when(adjustmentRepository.findAll()).thenReturn(List.of(adjustment));

        List<InventoryAdjustmentResponse> result = inventoryService.findByWarehouse(1L);

        assertEquals(1, result.size());
        assertEquals("Almacén Central", result.get(0).getWarehouseName());
    }

    @Test
    void findByWarehouse_almacenNoExiste_lanzaExcepcion() {
        when(warehouseRepository.findById(99L)).thenReturn(Optional.empty());

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> inventoryService.findByWarehouse(99L));
        assertEquals("Almacén no encontrado", ex.getMessage());
    }

    // --- GET STOCK BY WAREHOUSE ---

    @Test
    void getStockByWarehouse_almacenExiste_retornaStock() {
        WarehouseStock ws = WarehouseStock.builder()
                .id(1L)
                .warehouse(mockWarehouse)
                .product(mockProduct)
                .stock(75)
                .build();

        when(warehouseRepository.findById(1L)).thenReturn(Optional.of(mockWarehouse));
        when(warehouseStockRepository.findByWarehouse(mockWarehouse)).thenReturn(List.of(ws));

        List<WarehouseStockResponse> result = inventoryService.getStockByWarehouse(1L);

        assertEquals(1, result.size());
        assertEquals("Malbec Reserva", result.get(0).getProductName());
        assertEquals("Almacén Central", result.get(0).getWarehouseName());
        assertEquals(75, result.get(0).getStock());
    }

    @Test
    void getStockByWarehouse_almacenNoExiste_lanzaExcepcion() {
        when(warehouseRepository.findById(99L)).thenReturn(Optional.empty());

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> inventoryService.getStockByWarehouse(99L));
        assertEquals("Almacén no encontrado", ex.getMessage());
    }

    // --- ADJUST ---

    @Test
    void adjust_productoYAlmacenExisten_ajustaStockCorrectamente() {
        AdjustStockRequest request = new AdjustStockRequest();
        request.setProductId(1L);
        request.setWarehouseId(1L);
        request.setNewStock(60);
        request.setReason("Ajuste por inventario físico");

        WarehouseStock ws = WarehouseStock.builder()
                .id(1L)
                .warehouse(mockWarehouse)
                .product(mockProduct)
                .stock(100)
                .build();

        InventoryAdjustment savedAdjustment = InventoryAdjustment.builder()
                .id(1L)
                .product(mockProduct)
                .warehouse(mockWarehouse)
                .previousStock(100)
                .newStock(60)
                .reason("Ajuste por inventario físico")
                .createdAt(LocalDateTime.now())
                .build();

        when(productRepository.findById(1L)).thenReturn(Optional.of(mockProduct));
        when(warehouseRepository.findById(1L)).thenReturn(Optional.of(mockWarehouse));
        when(warehouseStockRepository.findByWarehouseAndProduct(mockWarehouse, mockProduct))
                .thenReturn(Optional.of(ws));
        when(warehouseStockRepository.sumStockByProduct(mockProduct)).thenReturn(60);
        when(adjustmentRepository.save(any(InventoryAdjustment.class))).thenReturn(savedAdjustment);

        InventoryAdjustmentResponse response = inventoryService.adjust(request);

        assertNotNull(response);
        assertEquals(100, response.getPreviousStock());
        assertEquals(60, response.getNewStock());
        assertEquals("Ajuste por inventario físico", response.getReason());
        assertEquals(60, ws.getStock());
        verify(warehouseStockRepository).save(ws);
        verify(productRepository).save(mockProduct);
    }
    @Test
    void adjust_sinStockPrevioEnAlmacen_creaRegistroNuevo() {
        AdjustStockRequest request = new AdjustStockRequest();
        request.setProductId(1L);
        request.setWarehouseId(1L);
        request.setNewStock(20);
        request.setReason("Primera carga");

        InventoryAdjustment savedAdjustment = InventoryAdjustment.builder()
                .id(2L)
                .product(mockProduct)
                .warehouse(mockWarehouse)
                .previousStock(0)
                .newStock(20)
                .reason("Primera carga")
                .createdAt(LocalDateTime.now())
                .build();

        when(productRepository.findById(1L)).thenReturn(Optional.of(mockProduct));
        when(warehouseRepository.findById(1L)).thenReturn(Optional.of(mockWarehouse));
        when(warehouseStockRepository.findByWarehouseAndProduct(mockWarehouse, mockProduct))
                .thenReturn(Optional.empty()); // no existe aún
        when(warehouseStockRepository.sumStockByProduct(mockProduct)).thenReturn(20);
        when(adjustmentRepository.save(any(InventoryAdjustment.class))).thenReturn(savedAdjustment);

        InventoryAdjustmentResponse response = inventoryService.adjust(request);

        assertEquals(0,  response.getPreviousStock());
        assertEquals(20, response.getNewStock());
        verify(warehouseStockRepository).save(any(WarehouseStock.class));
    }

    @Test
    void adjust_productoNoExiste_lanzaExcepcion() {
        AdjustStockRequest request = new AdjustStockRequest();
        request.setProductId(99L);
        request.setWarehouseId(1L);
        request.setNewStock(10);

        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> inventoryService.adjust(request));
        assertEquals("Producto no encontrado", ex.getMessage());
    }

    @Test
    void adjust_almacenNoExiste_lanzaExcepcion() {
        AdjustStockRequest request = new AdjustStockRequest();
        request.setProductId(1L);
        request.setWarehouseId(99L);
        request.setNewStock(10);

        when(productRepository.findById(1L)).thenReturn(Optional.of(mockProduct));
        when(warehouseRepository.findById(99L)).thenReturn(Optional.empty());

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> inventoryService.adjust(request));
        assertEquals("Almacén no encontrado", ex.getMessage());
    }
}