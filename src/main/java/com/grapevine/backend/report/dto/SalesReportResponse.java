package com.grapevine.backend.report.dto;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@Builder
public class SalesReportResponse {

    private Long totalOrders;

    private BigDecimal totalSales;

}