package com.grapevine.backend.report.dto;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@Builder
public class CashReportResponse {

    private Long openedRegisters;

    private BigDecimal totalCash;

}