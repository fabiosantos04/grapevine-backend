package com.grapevine.backend.purchaserequest;

import com.grapevine.backend.product.ProductRepository;
import com.grapevine.backend.purchaserequest.dto.CreatePurchaseRequestDto;
import com.grapevine.backend.purchaserequest.dto.PurchaseRequestResponse;
import com.grapevine.backend.user.User;

import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PurchaseRequestService {

    private final PurchaseRequestRepository purchaseRequestRepository;
    private final ProductRepository         productRepository;

    public List<PurchaseRequestResponse> findAll() {
        return purchaseRequestRepository.findAllByOrderByCreatedAtDesc()
                .stream().map(this::toResponse).toList();
    }

    public PurchaseRequestResponse create(CreatePurchaseRequestDto dto) {
        User user = (User) SecurityContextHolder.getContext().getAuthentication().getPrincipal();

        PurchaseRequest request = PurchaseRequest.builder()
                .product(productRepository.findById(dto.getProductId())
                        .orElseThrow(() -> new RuntimeException("Producto no encontrado")))
                .requestedBy(user.getFullName())
                .quantity(dto.getQuantity())
                .justification(dto.getJustification())
                .status(PurchaseRequestStatus.PENDING)
                .purchaseCreated(false)
                .createdAt(LocalDateTime.now())
                .build();

        return toResponse(purchaseRequestRepository.save(request));
    }

    public PurchaseRequestResponse updateStatus(Long id, PurchaseRequestStatus status) {
        PurchaseRequest request = purchaseRequestRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Solicitud no encontrada"));
        request.setStatus(status);
        return toResponse(purchaseRequestRepository.save(request));
    }

    public PurchaseRequestResponse markPurchaseCreated(Long id) {
        PurchaseRequest request = purchaseRequestRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Solicitud no encontrada"));
        request.setPurchaseCreated(true);
        return toResponse(purchaseRequestRepository.save(request));
    }

    private PurchaseRequestResponse toResponse(PurchaseRequest r) {
        return PurchaseRequestResponse.builder()
                .id(r.getId())
                .productName(r.getProduct().getName())
                .requestedBy(r.getRequestedBy())
                .quantity(r.getQuantity())
                .justification(r.getJustification())
                .status(r.getStatus())
                .purchaseCreated(r.getPurchaseCreated())
                .createdAt(r.getCreatedAt())
                .build();
    }
}