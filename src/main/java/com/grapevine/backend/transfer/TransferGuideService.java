package com.grapevine.backend.transfer;

import com.grapevine.backend.model.User;
import com.grapevine.backend.product.ProductRepository;
import com.grapevine.backend.transfer.dto.CreateTransferGuideRequest;
import com.grapevine.backend.transfer.dto.TransferGuideItemResponse;
import com.grapevine.backend.transfer.dto.TransferGuideResponse;
import com.grapevine.backend.warehouse.WarehouseRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TransferGuideService {

    private final TransferGuideRepository transferGuideRepository;
    private final ProductRepository       productRepository;
    private final WarehouseRepository     warehouseRepository;

    public List<TransferGuideResponse> findAll() {
        return transferGuideRepository.findAllByOrderByCreatedAtDesc()
                .stream().map(this::toResponse).toList();
    }

    public TransferGuideResponse create(CreateTransferGuideRequest request) {
        User user = (User) SecurityContextHolder.getContext().getAuthentication().getPrincipal();

        TransferGuide guide = TransferGuide.builder()
                .type(request.getType())
                .originWarehouse(request.getOriginWarehouseId() != null
                        ? warehouseRepository.findById(request.getOriginWarehouseId()).orElse(null)
                        : null)
                .destinationWarehouse(request.getDestinationWarehouseId() != null
                        ? warehouseRepository.findById(request.getDestinationWarehouseId()).orElse(null)
                        : null)
                .description(request.getDescription())
                .createdBy(user.getFullName())
                .createdAt(LocalDateTime.now())
                .build();

        if (request.getItems() != null) {
            List<TransferGuideItem> items = request.getItems().stream()
                    .map(i -> TransferGuideItem.builder()
                            .guide(guide)
                            .product(productRepository.findById(i.getProductId())
                                    .orElseThrow(() -> new RuntimeException("Producto no encontrado")))
                            .quantity(i.getQuantity())
                            .build())
                    .toList();
            guide.setItems(items);
        }

        return toResponse(transferGuideRepository.save(guide));
    }

    private TransferGuideResponse toResponse(TransferGuide g) {
        return TransferGuideResponse.builder()
                .id(g.getId())
                .type(g.getType())
                .originWarehouse(g.getOriginWarehouse() != null ? g.getOriginWarehouse().getName() : "—")
                .destinationWarehouse(g.getDestinationWarehouse() != null ? g.getDestinationWarehouse().getName() : "—")
                .description(g.getDescription())
                .createdBy(g.getCreatedBy())
                .createdAt(g.getCreatedAt())
                .items(g.getItems() != null ? g.getItems().stream()
                        .map(i -> TransferGuideItemResponse.builder()
                                .productName(i.getProduct().getName())
                                .quantity(i.getQuantity())
                                .build())
                        .toList() : List.of())
                .build();
    }
}