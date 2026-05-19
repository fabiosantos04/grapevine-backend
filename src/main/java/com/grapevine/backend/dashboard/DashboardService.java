package com.grapevine.backend.dashboard;

import com.grapevine.backend.dashboard.dto.DashboardResponse;
import com.grapevine.backend.order.OrderRepository;
import com.grapevine.backend.product.ProductRepository;
import com.grapevine.backend.purchase.PurchaseRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;
    private final PurchaseRepository purchaseRepository;

    public DashboardResponse getMetrics() {

        Long totalProducts =
                productRepository.count();

        Long totalOrders =
                orderRepository.count();

        Long totalPurchases =
                purchaseRepository.count();

        BigDecimal totalSales =
                orderRepository.getTotalSales();

        LocalDateTime start =
                LocalDateTime.now()
                        .toLocalDate()
                        .atStartOfDay();

        LocalDateTime end =
                start.plusDays(1);

        BigDecimal todaySales =
                orderRepository.getTodaySales(
                        start,
                        end
                );

        Long lowStockProducts =
                (long) productRepository
                        .findByStockLessThanEqual(5)
                        .size();

        return DashboardResponse.builder()
                .totalProducts(totalProducts)
                .totalOrders(totalOrders)
                .totalPurchases(totalPurchases)
                .totalSales(totalSales)
                .todaySales(todaySales)
                .lowStockProducts(lowStockProducts)
                .build();
    }
}