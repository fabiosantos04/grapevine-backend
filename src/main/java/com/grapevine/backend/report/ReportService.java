package com.grapevine.backend.report;

import com.grapevine.backend.cash.CashRegisterRepository;
import com.grapevine.backend.order.OrderRepository;
import com.grapevine.backend.product.ProductRepository;
import com.grapevine.backend.purchase.PurchaseRepository;
import com.grapevine.backend.report.dto.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
public class ReportService {

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final CashRegisterRepository cashRegisterRepository;
    private final PurchaseRepository purchaseRepository;

    public SalesReportResponse getSalesReport() {

        return SalesReportResponse.builder()
                .totalOrders(orderRepository.count())
                .totalSales(orderRepository.getTotalSales())
                .build();
    }

    public InventoryReportResponse getInventoryReport() {

        return InventoryReportResponse.builder()
                .totalProducts(productRepository.count())
                .lowStockProducts(
                        (long) productRepository
                                .findByStockLessThanEqual(5)
                                .size()
                )
                .build();
    }

    public CashReportResponse getCashReport() {
        BigDecimal totalCash =
                cashRegisterRepository.findAll()
                    .stream()
                    .map(register ->
                        register.getClosingAmount() == null
                            ? BigDecimal.ZERO
                            : register.getClosingAmount()
                    )
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

        return CashReportResponse.builder()
            .openedRegisters(
                    cashRegisterRepository.count()
            )
            .totalCash(totalCash)
            .build();
    }

    public PurchaseReportResponse getPurchaseReport() {

        BigDecimal totalSpent =
                purchaseRepository.findAll()
                        .stream()
                        .map(purchase -> purchase.getTotal())
                        .reduce(BigDecimal.ZERO, BigDecimal::add);

        return PurchaseReportResponse.builder()
                .totalPurchases(purchaseRepository.count())
                .totalSpent(totalSpent)
                .build();
    }

}