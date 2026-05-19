package com.grapevine.backend.order;

import com.grapevine.backend.order.dto.CreateOrderItemRequest;
import com.grapevine.backend.order.dto.CreateOrderRequest;
import com.grapevine.backend.order.dto.OrderDetailResponse;
import com.grapevine.backend.order.dto.OrderResponse;
import com.grapevine.backend.product.Product;
import com.grapevine.backend.product.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepository;

    private final ProductRepository productRepository;

    public OrderResponse create(
            CreateOrderRequest request
    ) {

        List<OrderDetail> details = new ArrayList<>();

        BigDecimal total = BigDecimal.ZERO;

        Order order = Order.builder()
                .customerName(request.getCustomerName())
                .customerDocument(request.getCustomerDocument())
                .status(OrderStatus.PAID)
                .createdAt(LocalDateTime.now())
                .build();

        for (CreateOrderItemRequest item : request.getItems()) {

            Product product = productRepository.findById(
                    item.getProductId()
            ).orElseThrow(() ->
                    new RuntimeException("Product not found")
            );

            if (product.getStock() < item.getQuantity()) {
                throw new RuntimeException(
                        "Insufficient stock for: "
                                + product.getName()
                );
            }

            product.setStock(
                    product.getStock()
                            - item.getQuantity()
            );

            productRepository.save(product);

            BigDecimal subtotal =
                    product.getPrice().multiply(
                            BigDecimal.valueOf(
                                    item.getQuantity()
                            )
                    );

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

        Order savedOrder =
                orderRepository.save(order);

        return mapToResponse(savedOrder);
    }

    public List<OrderResponse> findAll() {

        return orderRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    public OrderResponse findById(Long id) {

        Order order = orderRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException(
                                "Order not found"
                        )
                );

        return mapToResponse(order);
    }

    private OrderResponse mapToResponse(
            Order order
    ) {

        return OrderResponse.builder()
                .id(order.getId())
                .customerName(order.getCustomerName())
                .customerDocument(order.getCustomerDocument())
                .total(order.getTotal())
                .status(order.getStatus())
                .createdAt(order.getCreatedAt())
                .details(
                        order.getDetails()
                                .stream()
                                .map(detail ->
                                        OrderDetailResponse.builder()
                                                .productId(
                                                        detail.getProduct().getId()
                                                )
                                                .productName(
                                                        detail.getProduct().getName()
                                                )
                                                .quantity(
                                                        detail.getQuantity()
                                                )
                                                .price(
                                                        detail.getPrice()
                                                )
                                                .subtotal(
                                                        detail.getSubtotal()
                                                )
                                                .build()
                                )
                                .toList()
                )
                .build();
    }
}