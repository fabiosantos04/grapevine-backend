package com.grapevine.backend.inventory;

import com.grapevine.backend.inventory.dto.AdjustStockRequest;
import com.grapevine.backend.inventory.dto.InventoryAdjustmentResponse;
import com.grapevine.backend.warehouse_stock.WarehouseStockResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/inventory")
@RequiredArgsConstructor
public class InventoryController {

    private final InventoryService inventoryService;

    @GetMapping
    public List<InventoryAdjustmentResponse> findAll(
            @RequestParam(required = false) Long warehouseId) {
        if (warehouseId != null) return inventoryService.findByWarehouse(warehouseId);
        return inventoryService.findAll();
    }

    @GetMapping("/stock")
    public List<WarehouseStockResponse> getStock(
            @RequestParam(required = false) Long warehouseId) {
        if (warehouseId != null) return inventoryService.getStockByWarehouse(warehouseId);
        return inventoryService.getAllStock();
    }

    @PostMapping("/adjust")
    public InventoryAdjustmentResponse adjust(@RequestBody AdjustStockRequest request) {
        return inventoryService.adjust(request);
    }
}