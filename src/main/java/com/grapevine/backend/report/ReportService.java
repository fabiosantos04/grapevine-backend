package com.grapevine.backend.report;

import com.grapevine.backend.cash.CashRegisterRepository;
import com.grapevine.backend.order.Order;
import com.grapevine.backend.order.OrderRepository;
import com.grapevine.backend.product.ProductRepository;
import com.grapevine.backend.purchase.Purchase;
import com.grapevine.backend.purchase.PurchaseRepository;
import com.grapevine.backend.report.dto.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.TextStyle;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ReportService {

    private final OrderRepository        orderRepository;
    private final ProductRepository      productRepository;
    private final CashRegisterRepository cashRegisterRepository;
    private final PurchaseRepository     purchaseRepository;

    public SalesReportResponse getSalesReport() {
        return SalesReportResponse.builder()
                .totalOrders(orderRepository.count())
                .totalSales(orderRepository.getTotalSales())
                .build();
    }

    public InventoryReportResponse getInventoryReport() {
        return InventoryReportResponse.builder()
                .totalProducts(productRepository.count())
                .lowStockProducts((long) productRepository.findByStockLessThanEqual(5).size())
                .build();
    }

    public CashReportResponse getCashReport() {
        BigDecimal totalCash = cashRegisterRepository.findAll().stream()
                .map(r -> r.getClosingAmount() == null ? BigDecimal.ZERO : r.getClosingAmount())
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return CashReportResponse.builder()
                .openedRegisters(cashRegisterRepository.count())
                .totalCash(totalCash)
                .build();
    }

    public PurchaseReportResponse getPurchaseReport() {
        BigDecimal totalSpent = purchaseRepository.findAll().stream()
                .map(Purchase::getTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return PurchaseReportResponse.builder()
                .totalPurchases(purchaseRepository.count())
                .totalSpent(totalSpent)
                .build();
    }

    public FullReportResponse getFullReport() {
        List<Order>    orders    = orderRepository.findAll();
        List<Purchase> purchases = purchaseRepository.findAll();

        // Agrupar por mes (últimos 6 meses)
        List<MonthlyDataPoint> monthly = buildMonthlyData(orders, purchases);

        BigDecimal totalSales = orders.stream()
                .map(Order::getTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalSpent = purchases.stream()
                .map(Purchase::getTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalCash = cashRegisterRepository.findAll().stream()
                .map(r -> r.getClosingAmount() == null ? BigDecimal.ZERO : r.getClosingAmount())
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return FullReportResponse.builder()
                .totalOrders((long) orders.size())
                .totalSales(totalSales)
                .openedRegisters(cashRegisterRepository.count())
                .totalCash(totalCash)
                .totalProducts(productRepository.count())
                .lowStockProducts((long) productRepository.findByStockLessThanEqual(5).size())
                .totalPurchases((long) purchases.size())
                .totalSpent(totalSpent)
                .monthly(monthly)
                .build();
    }

    private List<MonthlyDataPoint> buildMonthlyData(List<Order> orders, List<Purchase> purchases) {
        List<MonthlyDataPoint> result = new ArrayList<>();
        LocalDateTime now = LocalDateTime.now();

        for (int i = 5; i >= 0; i--) {
            LocalDateTime month = now.minusMonths(i);
            int m = month.getMonthValue();
            int y = month.getYear();

            BigDecimal sales = orders.stream()
                    .filter(o -> o.getCreatedAt() != null
                            && o.getCreatedAt().getMonthValue() == m
                            && o.getCreatedAt().getYear() == y)
                    .map(Order::getTotal)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            BigDecimal spent = purchases.stream()
                    .filter(p -> p.getCreatedAt() != null
                            && p.getCreatedAt().getMonthValue() == m
                            && p.getCreatedAt().getYear() == y)
                    .map(Purchase::getTotal)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            String label = month.getMonth()
                    .getDisplayName(TextStyle.SHORT, new Locale("es", "PE"));

            result.add(MonthlyDataPoint.builder()
                    .month(label)
                    .sales(sales)
                    .purchases(spent)
                    .build());
        }

        return result;
    }
}