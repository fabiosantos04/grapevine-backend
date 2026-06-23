package com.grapevine.backend.warehouse;

import com.grapevine.backend.warehouse.dto.CreateWarehouseRequest;
import com.grapevine.backend.warehouse.dto.UpdateWarehouseRequest;
import com.grapevine.backend.warehouse.dto.WarehouseResponse;
import com.grapevine.backend.warehouse_stock.WarehouseStockResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/warehouses")
@RequiredArgsConstructor
public class WarehouseController {

    private final WarehouseService warehouseService;

    @PostMapping
    @PreAuthorize("hasAnyRole('LOGISTICA', 'SOFTWARE_ENGINEER')")
    public WarehouseResponse create(@RequestBody CreateWarehouseRequest request) {
        return warehouseService.create(request);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('LOGISTICA', 'SOFTWARE_ENGINEER')")
    public List<WarehouseResponse> findAll() {
        return warehouseService.findAll();
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('LOGISTICA', 'SOFTWARE_ENGINEER')")
    public WarehouseResponse update(@PathVariable Long id,
                                    @RequestBody UpdateWarehouseRequest request) {
        return warehouseService.update(id, request);
    }

    @PatchMapping("/{id}/toggle-active")
    @PreAuthorize("hasAnyRole('LOGISTICA', 'SOFTWARE_ENGINEER')")
    public WarehouseResponse toggleActive(@PathVariable Long id) {
        return warehouseService.toggleActive(id);
    }

    @GetMapping("/{id}/stock")
    @PreAuthorize("hasAnyRole('LOGISTICA', 'SOFTWARE_ENGINEER')")
    public List<WarehouseStockResponse> getStock(@PathVariable Long id) {
        return warehouseService.getStock(id);
    }
}
