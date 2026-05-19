package com.grapevine.backend.report.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class InventoryReportResponse {

    private Long totalProducts;

    private Long lowStockProducts;

}