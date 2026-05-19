package com.grapevine.backend.inventory;

import com.grapevine.backend.inventory.dto.AdjustStockRequest;
import com.grapevine.backend.inventory.dto.InventoryAdjustmentResponse;
import com.grapevine.backend.product.Product;
import com.grapevine.backend.product.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class InventoryService {

    private final InventoryAdjustmentRepository adjustmentRepository;
    private final ProductRepository             productRepository;

    public List<InventoryAdjustmentResponse> findAll() {
        return adjustmentRepository.findAll().stream()
                .map(a -> InventoryAdjustmentResponse.builder()
                        .id(a.getId())
                        .productName(a.getProduct().getName())
                        .previousStock(a.getPreviousStock())
                        .newStock(a.getNewStock())
                        .reason(a.getReason())
                        .createdAt(a.getCreatedAt())
                        .build())
                .toList();
    }

    public InventoryAdjustmentResponse adjust(AdjustStockRequest request) {
        Product product = productRepository.findById(request.getProductId())
                .orElseThrow(() -> new RuntimeException("Producto no encontrado"));

        Integer previousStock = product.getStock();

        product.setStock(request.getNewStock());
        productRepository.save(product);

        InventoryAdjustment adjustment = InventoryAdjustment.builder()
                .product(product)
                .previousStock(previousStock)
                .newStock(request.getNewStock())
                .reason(request.getReason())
                .createdAt(LocalDateTime.now())
                .build();

        InventoryAdjustment saved = adjustmentRepository.save(adjustment);

        return InventoryAdjustmentResponse.builder()
                .id(saved.getId())
                .productName(product.getName())
                .previousStock(previousStock)
                .newStock(request.getNewStock())
                .reason(request.getReason())
                .createdAt(saved.getCreatedAt())
                .build();
    }
}