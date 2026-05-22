package com.grapevine.backend.report.dto;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@Builder
public class MonthlyDataPoint {

    private String month;
    private BigDecimal sales;
    private BigDecimal purchases;
}