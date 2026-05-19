package com.grapevine.backend.order;

import com.grapevine.backend.order.dto.CreateOrderRequest;
import com.grapevine.backend.order.dto.OrderResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    @PostMapping
    @PreAuthorize(
            "hasAnyRole('ADMIN','CAJERO','VENDEDOR')"
    )
    public OrderResponse create(
            @RequestBody CreateOrderRequest request
    ) {

        return orderService.create(request);
    }

    @GetMapping
    @PreAuthorize(
            "hasAnyRole('ADMIN','CAJERO','VENDEDOR')"
    )
    public List<OrderResponse> findAll() {

        return orderService.findAll();
    }

    @GetMapping("/{id}")
    @PreAuthorize(
            "hasAnyRole('ADMIN','CAJERO','VENDEDOR')"
    )
    public OrderResponse findById(
            @PathVariable Long id
    ) {

        return orderService.findById(id);
    }
}