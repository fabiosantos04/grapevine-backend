package com.grapevine.backend.report;

import com.grapevine.backend.cash.CashRegister;
import com.grapevine.backend.cash.CashRegisterRepository;
import com.grapevine.backend.order.Order;
import com.grapevine.backend.order.OrderRepository;
import com.grapevine.backend.order.OrderStatus;
import com.grapevine.backend.product.ProductRepository;
import com.grapevine.backend.purchase.Purchase;
import com.grapevine.backend.purchase.PurchaseRepository;
import com.grapevine.backend.purchase.PurchaseStatus;
import com.grapevine.backend.report.dto.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.*;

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
                .filter(p -> p.getStatus() == PurchaseStatus.PAID)
                .map(Purchase::getTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return PurchaseReportResponse.builder()
                .totalPurchases(purchaseRepository.count())
                .totalSpent(totalSpent)
                .build();
    }

    public FullReportResponse getFullReport(LocalDate start, LocalDate end) {

        List<Order>    allOrders    = orderRepository.findAll();
        List<Purchase> allPurchases = purchaseRepository.findAll();

        if (start != null && end != null) {
            return buildRangeReport(start, end, allOrders, allPurchases);
        }

        return buildDefaultReport(allOrders, allPurchases);
    }

    private FullReportResponse buildDefaultReport(List<Order> orders, List<Purchase> purchases) {

        List<MonthlyDataPoint> monthly = buildMonthlyData(orders, purchases);

        BigDecimal totalSales = sumPaidOrders(orders);
        BigDecimal totalSpent = sumPaidPurchases(purchases);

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

    private FullReportResponse buildRangeReport(LocalDate start, LocalDate end,
                                                 List<Order> orders, List<Purchase> purchases) {

        LocalDateTime rangeStart = start.atStartOfDay();
        LocalDateTime rangeEnd   = end.atTime(23, 59, 59);

        List<Order> filteredOrders = orders.stream()
                .filter(o -> o.getCreatedAt() != null
                        && !o.getCreatedAt().isBefore(rangeStart)
                        && !o.getCreatedAt().isAfter(rangeEnd))
                .toList();

        List<Purchase> filteredPurchases = purchases.stream()
                .filter(p -> p.getCreatedAt() != null
                        && !p.getCreatedAt().isBefore(rangeStart)
                        && !p.getCreatedAt().isAfter(rangeEnd))
                .toList();

        List<CashRegister> filteredCash = cashRegisterRepository.findAll().stream()
                .filter(c -> c.getOpenedAt() != null
                        && !c.getOpenedAt().isBefore(rangeStart)
                        && !c.getOpenedAt().isAfter(rangeEnd))
                .toList();

        BigDecimal totalCash = filteredCash.stream()
                .map(c -> c.getClosingAmount() == null ? BigDecimal.ZERO : c.getClosingAmount())
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        List<MonthlyDataPoint> daily = buildDailyData(start, end, filteredOrders, filteredPurchases);

        return FullReportResponse.builder()
                .totalOrders((long) filteredOrders.size())
                .totalSales(sumPaidOrders(filteredOrders))
                .openedRegisters((long) filteredCash.size())
                .totalCash(totalCash)
                .totalProducts(productRepository.count())
                .lowStockProducts((long) productRepository.findByStockLessThanEqual(5).size())
                .totalPurchases((long) filteredPurchases.size())
                .totalSpent(sumPaidPurchases(filteredPurchases))
                .monthly(daily)
                .build();
    }

    private BigDecimal sumPaidOrders(List<Order> orders) {
        return orders.stream()
                .filter(o -> o.getStatus() == OrderStatus.PAID)
                .map(Order::getTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal sumPaidPurchases(List<Purchase> purchases) {
        return purchases.stream()
                .filter(p -> p.getStatus() == PurchaseStatus.PAID)
                .map(Purchase::getTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private List<MonthlyDataPoint> buildMonthlyData(List<Order> orders, List<Purchase> purchases) {
        List<MonthlyDataPoint> result = new ArrayList<>();
        LocalDateTime now = LocalDateTime.now();

        for (int i = 5; i >= 0; i--) {
            LocalDateTime month = now.minusMonths(i);
            int m = month.getMonthValue();
            int y = month.getYear();

            BigDecimal sales = orders.stream()
                    .filter(o -> o.getStatus() == OrderStatus.PAID
                            && o.getCreatedAt() != null
                            && o.getCreatedAt().getMonthValue() == m
                            && o.getCreatedAt().getYear() == y)
                    .map(Order::getTotal)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            BigDecimal spent = purchases.stream()
                    .filter(p -> p.getStatus() == PurchaseStatus.PAID
                            && p.getCreatedAt() != null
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

    private List<MonthlyDataPoint> buildDailyData(LocalDate start, LocalDate end,
                                                   List<Order> orders, List<Purchase> purchases) {
        List<MonthlyDataPoint> result = new ArrayList<>();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM");

        LocalDate current = start;
        while (!current.isAfter(end)) {

            LocalDate day = current;

            BigDecimal sales = orders.stream()
                    .filter(o -> o.getStatus() == OrderStatus.PAID
                            && o.getCreatedAt() != null
                            && o.getCreatedAt().toLocalDate().isEqual(day))
                    .map(Order::getTotal)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            BigDecimal spent = purchases.stream()
                    .filter(p -> p.getStatus() == PurchaseStatus.PAID
                            && p.getCreatedAt() != null
                            && p.getCreatedAt().toLocalDate().isEqual(day))
                    .map(Purchase::getTotal)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            result.add(MonthlyDataPoint.builder()
                    .month(day.format(formatter))
                    .sales(sales)
                    .purchases(spent)
                    .build());

            current = current.plusDays(1);
        }

        return result;
    }
}