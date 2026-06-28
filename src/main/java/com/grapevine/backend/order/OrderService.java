package com.grapevine.backend.order;

import com.grapevine.backend.audit.AuditLogService;
import com.grapevine.backend.order.dto.CreateOrderItemRequest;
import com.grapevine.backend.order.dto.CreateOrderRequest;
import com.grapevine.backend.order.dto.OrderDetailResponse;
import com.grapevine.backend.order.dto.OrderResponse;
import com.grapevine.backend.product.Product;
import com.grapevine.backend.product.ProductRepository;
import com.grapevine.backend.warehouse.Warehouse;
import com.grapevine.backend.warehouse.WarehouseRepository;
import com.grapevine.backend.warehouse_stock.WarehouseStock;
import com.grapevine.backend.warehouse_stock.WarehouseStockRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository          orderRepository;
    private final ProductRepository        productRepository;
    private final WarehouseRepository      warehouseRepository;
    private final WarehouseStockRepository warehouseStockRepository;
    private final AuditLogService          auditLogService;

    @Transactional
    public OrderResponse create(CreateOrderRequest request) {

        Warehouse warehouse = warehouseRepository.findById(request.getWarehouseId())
                .orElseThrow(() -> new RuntimeException("Almacén no encontrado"));

        List<OrderDetail> details = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;

        Order order = Order.builder()
                .customerName(request.getCustomerName())
                .customerDocument(request.getCustomerDocument())
                .warehouse(warehouse)
                .status(OrderStatus.PAID)
                .createdAt(LocalDateTime.now())
                .build();

        for (CreateOrderItemRequest item : request.getItems()) {

            Product product = productRepository.findById(item.getProductId())
                    .orElseThrow(() -> new RuntimeException("Producto no encontrado"));

            WarehouseStock ws = warehouseStockRepository
                    .findByWarehouseAndProduct(warehouse, product)
                    .orElseThrow(() -> new RuntimeException(
                            "El producto " + product.getName()
                            + " no tiene stock en el almacén " + warehouse.getName()));

            if (ws.getStock() < item.getQuantity()) {
                throw new RuntimeException(
                        "Stock insuficiente para: " + product.getName()
                        + " (disponible en " + warehouse.getName() + ": " + ws.getStock() + ")");
            }

            ws.setStock(ws.getStock() - item.getQuantity());
            warehouseStockRepository.save(ws);

            Integer totalStock = warehouseStockRepository.sumStockByProduct(product);
            product.setStock(totalStock != null ? totalStock : 0);
            productRepository.save(product);

            BigDecimal subtotal = product.getPrice()
                    .multiply(BigDecimal.valueOf(item.getQuantity()));
            total = total.add(subtotal);

            OrderDetail detail = OrderDetail.builder()
                    .order(order)
                    .product(product)
                    .quantity(item.getQuantity())
                    .price(product.getPrice())
                    .subtotal(subtotal)
                    .build();

            details.add(detail);
        }

        order.setTotal(total);
        order.setDetails(details);

        Order savedOrder = orderRepository.save(order);

        auditLogService.record("VENTA_CREADA",
                "Venta #" + savedOrder.getId() + " por S/ " + savedOrder.getTotal());

        return mapToResponse(savedOrder);
    }

    public List<OrderResponse> findAll() {
        return orderRepository.findAllByOrderByCreatedAtDesc()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    public OrderResponse findById(Long id) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Order not found"));
        return mapToResponse(order);
    }

    public List<OrderResponse> findByCustomerDocument(String document) {
        return orderRepository.findByCustomerDocumentOrderByCreatedAtDesc(document)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional
    public OrderResponse cancel(Long id, String reason) {

        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Venta no encontrada"));

        if (order.getStatus() == OrderStatus.CANCELLED) {
            throw new RuntimeException("La venta ya está anulada");
        }

        Warehouse warehouse = order.getWarehouse();

        if (warehouse != null) {
            for (OrderDetail detail : order.getDetails()) {

                Product product = detail.getProduct();

                WarehouseStock ws = warehouseStockRepository
                        .findByWarehouseAndProduct(warehouse, product)
                        .orElse(WarehouseStock.builder()
                                .warehouse(warehouse)
                                .product(product)
                                .stock(0)
                                .build());

                ws.setStock(ws.getStock() + detail.getQuantity());
                warehouseStockRepository.save(ws);

                Integer totalStock = warehouseStockRepository.sumStockByProduct(product);
                product.setStock(totalStock != null ? totalStock : 0);
                productRepository.save(product);
            }
        }

        order.setStatus(OrderStatus.CANCELLED);
        order.setCancelReason(reason);
        order.setCancelledAt(LocalDateTime.now());

        Order saved = orderRepository.save(order);

        auditLogService.record("VENTA_ANULADA", "Venta #" + saved.getId() + " anulada: " + reason);

        return mapToResponse(saved);
    }

    private OrderResponse mapToResponse(Order order) {

        return OrderResponse.builder()
                .id(order.getId())
                .customerName(order.getCustomerName())
                .customerDocument(order.getCustomerDocument())
                .warehouseName(order.getWarehouse() != null
                        ? order.getWarehouse().getName() : "—")
                .total(order.getTotal())
                .status(order.getStatus())
                .createdAt(order.getCreatedAt())
                .cancelReason(order.getCancelReason())
                .cancelledAt(order.getCancelledAt())
                .details(
                        order.getDetails()
                                .stream()
                                .map(detail ->
                                        OrderDetailResponse.builder()
                                                .productId(detail.getProduct().getId())
                                                .productName(detail.getProduct().getName())
                                                .quantity(detail.getQuantity())
                                                .price(detail.getPrice())
                                                .subtotal(detail.getSubtotal())
                                                .build()
                                )
                                .toList()
                )
                .build();
    }
}