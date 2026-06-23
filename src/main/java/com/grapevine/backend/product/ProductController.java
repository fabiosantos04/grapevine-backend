package com.grapevine.backend.product;

import com.grapevine.backend.product.dto.CreateProductRequest;
import com.grapevine.backend.product.dto.ProductResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;

    @PostMapping
    @PreAuthorize("hasAnyRole('LOGISTICA', 'SOFTWARE_ENGINEER')")
    public ProductResponse create(@RequestBody CreateProductRequest request) {
        return productService.create(request);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('CAJERO', 'VENDEDOR', 'LOGISTICA', 'SOFTWARE_ENGINEER')")
    public List<ProductResponse> findAll() {
        return productService.findAll();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('CAJERO', 'VENDEDOR', 'LOGISTICA', 'SOFTWARE_ENGINEER')")
    public ProductResponse findById(@PathVariable Long id) {
        return productService.findById(id);
    }

    @PutMapping("/{id}/stock")
    @PreAuthorize("hasAnyRole('LOGISTICA', 'SOFTWARE_ENGINEER')")
    public ProductResponse updateStock(@PathVariable Long id,
                                       @RequestParam Integer stock) {
        return productService.updateStock(id, stock);
    }
}
