package com.grapevine.backend.dashboard.dto;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@Builder
public class DashboardResponse {

    private Long totalProducts;

    private Long totalOrders;

    private Long totalPurchases;

    private BigDecimal totalSales;

    private BigDecimal todaySales;

    private Long lowStockProducts;
}