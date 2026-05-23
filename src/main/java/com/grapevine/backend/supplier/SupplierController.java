package com.grapevine.backend.supplier;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/suppliers")
@RequiredArgsConstructor
public class SupplierController {

    private final SupplierService supplierService;

    @PostMapping
    public Supplier create(@RequestBody Supplier supplier) {
        return supplierService.create(supplier);
    }

    @GetMapping
    public List<Supplier> findAll() {
        return supplierService.findAll();
    }

    @PatchMapping("/{id}/toggle-active")
    public Supplier toggleActive(@PathVariable Long id) {
        return supplierService.toggleActive(id);
    }
}