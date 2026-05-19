package com.grapevine.backend.warehouse;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/warehouses")
@RequiredArgsConstructor
public class WarehouseController {

    private final WarehouseService warehouseService;

    @PostMapping
    public Warehouse create(
            @RequestBody Warehouse warehouse
    ) {

        return warehouseService.create(warehouse);
    }

    @GetMapping
    public List<Warehouse> findAll() {

        return warehouseService.findAll();
    }
}