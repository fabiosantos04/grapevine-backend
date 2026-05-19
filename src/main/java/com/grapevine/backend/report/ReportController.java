package com.grapevine.backend.report;

import com.grapevine.backend.report.dto.CashReportResponse;
import com.grapevine.backend.report.dto.InventoryReportResponse;
import com.grapevine.backend.report.dto.PurchaseReportResponse;
import com.grapevine.backend.report.dto.SalesReportResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
public class ReportController {

    private final ReportService reportService;

    @GetMapping("/sales")
    public SalesReportResponse sales() {

        return reportService.getSalesReport();
    }

    @GetMapping("/inventory")
    public InventoryReportResponse inventory() {

        return reportService.getInventoryReport();
    }

    @GetMapping("/cash")
    public CashReportResponse cash() {

        return reportService.getCashReport();
    }

    @GetMapping("/purchases")
    public PurchaseReportResponse purchases() {

        return reportService.getPurchaseReport();
    }
}