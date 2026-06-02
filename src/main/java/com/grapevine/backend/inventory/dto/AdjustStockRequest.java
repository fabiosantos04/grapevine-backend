package com.grapevine.backend.inventory.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AdjustStockRequest {
    private Long    productId;
    private Long    warehouseId;
    private Integer newStock;
    private String  reason;
}