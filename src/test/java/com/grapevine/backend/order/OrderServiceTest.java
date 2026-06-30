package com.grapevine.backend.order;

import com.grapevine.backend.audit.AuditLogService;
import com.grapevine.backend.order.dto.CreateOrderItemRequest;
import com.grapevine.backend.order.dto.CreateOrderRequest;
import com.grapevine.backend.order.dto.OrderResponse;
import com.grapevine.backend.product.Product;
import com.grapevine.backend.product.ProductRepository;
import com.grapevine.backend.warehouse.Warehouse;
import com.grapevine.backend.warehouse.WarehouseRepository;
import com.grapevine.backend.warehouse_stock.WarehouseStock;
import com.grapevine.backend.warehouse_stock.WarehouseStockRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;
    @Mock
    private ProductRepository productRepository;
    @Mock
    private WarehouseRepository warehouseRepository;
    @Mock
    private WarehouseStockRepository warehouseStockRepository;
    @Mock
    private AuditLogService auditLogService;

    @InjectMocks
    private OrderService orderService;

    private Warehouse mockWarehouse;
    private Product mockProduct;
    private WarehouseStock mockStock;

    @BeforeEach
    void setUp() {
        mockWarehouse = Warehouse.builder()
                .id(1L)
                .name("Almacén Central")
                .active(true)
                .build();

        mockProduct = Product.builder()
                .id(1L)
                .name("Malbec Reserva")
                .price(new BigDecimal("89.90"))
                .stock(50)
                .active(true)
                .build();

        mockStock = WarehouseStock.builder()
                .id(1L)
                .warehouse(mockWarehouse)
                .product(mockProduct)
                .stock(50)
                .build();
    }

    @Test
    void create_ordenValida_retornaOrderResponse() {
        CreateOrderItemRequest item = new CreateOrderItemRequest();
        item.setProductId(1L);
        item.setQuantity(2);

        CreateOrderRequest request = new CreateOrderRequest();
        request.setCustomerName("Juan Pérez");
        request.setCustomerDocument("12345678");
        request.setWarehouseId(1L);
        request.setItems(List.of(item));

        Order savedOrder = Order.builder()
                .id(1L)
                .customerName("Juan Pérez")
                .customerDocument("12345678")
                .warehouse(mockWarehouse)
                .status(OrderStatus.PAID)
                .total(new BigDecimal("179.80"))
                .createdAt(LocalDateTime.now())
                .details(new ArrayList<>())
                .build();

        when(warehouseRepository.findById(1L)).thenReturn(Optional.of(mockWarehouse));
        when(productRepository.findById(1L)).thenReturn(Optional.of(mockProduct));
        when(warehouseStockRepository.findByWarehouseAndProduct(mockWarehouse, mockProduct))
                .thenReturn(Optional.of(mockStock));
        when(warehouseStockRepository.sumStockByProduct(mockProduct)).thenReturn(48);
        when(orderRepository.save(any(Order.class))).thenReturn(savedOrder);

        OrderResponse response = orderService.create(request);

        assertNotNull(response);
        assertEquals(1L, response.getId());
        assertEquals("Juan Pérez", response.getCustomerName());
        assertEquals(OrderStatus.PAID, response.getStatus());
        verify(warehouseStockRepository).save(mockStock);
        verify(productRepository).save(mockProduct);
    }

    @Test
    void create_almacenNoExiste_lanzaExcepcion() {
        CreateOrderRequest request = new CreateOrderRequest();
        request.setWarehouseId(99L);
        request.setItems(List.of());

        when(warehouseRepository.findById(99L)).thenReturn(Optional.empty());

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> orderService.create(request));
        assertEquals("Almacén no encontrado", ex.getMessage());
    }

    @Test
    void create_productoNoExiste_lanzaExcepcion() {
        CreateOrderItemRequest item = new CreateOrderItemRequest();
        item.setProductId(99L);
        item.setQuantity(1);

        CreateOrderRequest request = new CreateOrderRequest();
        request.setWarehouseId(1L);
        request.setItems(List.of(item));

        when(warehouseRepository.findById(1L)).thenReturn(Optional.of(mockWarehouse));
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> orderService.create(request));
        assertEquals("Producto no encontrado", ex.getMessage());
    }

    @Test
    void create_stockInsuficiente_lanzaExcepcion() {
        CreateOrderItemRequest item = new CreateOrderItemRequest();
        item.setProductId(1L);
        item.setQuantity(100); // más de lo disponible (50)

        CreateOrderRequest request = new CreateOrderRequest();
        request.setWarehouseId(1L);
        request.setItems(List.of(item));

        when(warehouseRepository.findById(1L)).thenReturn(Optional.of(mockWarehouse));
        when(productRepository.findById(1L)).thenReturn(Optional.of(mockProduct));
        when(warehouseStockRepository.findByWarehouseAndProduct(mockWarehouse, mockProduct))
                .thenReturn(Optional.of(mockStock));

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> orderService.create(request));
        assertTrue(ex.getMessage().contains("Stock insuficiente"));
    }

    @Test
    void create_sinStockEnAlmacen_lanzaExcepcion() {
        CreateOrderItemRequest item = new CreateOrderItemRequest();
        item.setProductId(1L);
        item.setQuantity(1);

        CreateOrderRequest request = new CreateOrderRequest();
        request.setWarehouseId(1L);
        request.setItems(List.of(item));

        when(warehouseRepository.findById(1L)).thenReturn(Optional.of(mockWarehouse));
        when(productRepository.findById(1L)).thenReturn(Optional.of(mockProduct));
        when(warehouseStockRepository.findByWarehouseAndProduct(mockWarehouse, mockProduct))
                .thenReturn(Optional.empty());

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> orderService.create(request));
        assertTrue(ex.getMessage().contains("no tiene stock en el almacén"));
    }
    @Test
    void findAll_retornaListaDeOrdenes() {
        Order order = Order.builder()
                .id(1L)
                .customerName("Ana Torres")
                .warehouse(mockWarehouse)
                .status(OrderStatus.PAID)
                .total(new BigDecimal("100.00"))
                .createdAt(LocalDateTime.now())
                .details(new ArrayList<>())
                .build();

        when(orderRepository.findAllByOrderByCreatedAtDesc()).thenReturn(List.of(order));

        List<OrderResponse> result = orderService.findAll();

        assertEquals(1, result.size());
        assertEquals("Ana Torres", result.get(0).getCustomerName());
    }

    @Test
    void findAll_sinOrdenes_retornaListaVacia() {
        when(orderRepository.findAllByOrderByCreatedAtDesc()).thenReturn(List.of());

        assertTrue(orderService.findAll().isEmpty());
    }

    // --- FIND BY ID ---

    @Test
    void findById_ordenExiste_retornaOrderResponse() {
        Order order = Order.builder()
                .id(1L)
                .customerName("Ana Torres")
                .warehouse(mockWarehouse)
                .status(OrderStatus.PAID)
                .total(new BigDecimal("100.00"))
                .createdAt(LocalDateTime.now())
                .details(new ArrayList<>())
                .build();

        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));

        OrderResponse response = orderService.findById(1L);

        assertNotNull(response);
        assertEquals(1L, response.getId());
    }

    @Test
    void findById_ordenNoExiste_lanzaExcepcion() {
        when(orderRepository.findById(99L)).thenReturn(Optional.empty());

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> orderService.findById(99L));
        assertEquals("Order not found", ex.getMessage());
    }

    // --- CANCEL ---

    @Test
    void cancel_ordenPagada_laAnula() {
        OrderDetail detail = OrderDetail.builder()
                .product(mockProduct)
                .quantity(2)
                .price(new BigDecimal("89.90"))
                .subtotal(new BigDecimal("179.80"))
                .build();

        Order order = Order.builder()
                .id(1L)
                .customerName("Juan Pérez")
                .warehouse(mockWarehouse)
                .status(OrderStatus.PAID)
                .total(new BigDecimal("179.80"))
                .createdAt(LocalDateTime.now())
                .details(List.of(detail))
                .build();

        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));
        when(warehouseStockRepository.findByWarehouseAndProduct(mockWarehouse, mockProduct))
                .thenReturn(Optional.of(mockStock));
        when(warehouseStockRepository.sumStockByProduct(mockProduct)).thenReturn(52);
        when(orderRepository.save(any(Order.class))).thenReturn(order);

        OrderResponse response = orderService.cancel(1L, "Error de digitación");

        assertEquals(OrderStatus.CANCELLED, order.getStatus());
        assertEquals("Error de digitación", order.getCancelReason());
        verify(warehouseStockRepository).save(mockStock);
    }

    @Test
    void cancel_ordenYaAnulada_lanzaExcepcion() {
        Order order = Order.builder()
                .id(1L)
                .status(OrderStatus.CANCELLED)
                .warehouse(mockWarehouse)
                .details(new ArrayList<>())
                .createdAt(LocalDateTime.now())
                .build();

        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> orderService.cancel(1L, "motivo"));
        assertEquals("La venta ya está anulada", ex.getMessage());
    }

    @Test
    void cancel_ordenNoExiste_lanzaExcepcion() {
        when(orderRepository.findById(99L)).thenReturn(Optional.empty());

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> orderService.cancel(99L, "motivo"));
        assertEquals("Venta no encontrada", ex.getMessage());
    }

}