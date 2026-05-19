package com.grapevine.backend.purchase.dto;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Getter
@Builder
public class PurchaseResponse {

    private Long id;
    private String supplierName;
    private String bankAccountName;
    private BigDecimal total;
    private LocalDateTime createdAt;
    private List<PurchaseItemResponse> items;
}