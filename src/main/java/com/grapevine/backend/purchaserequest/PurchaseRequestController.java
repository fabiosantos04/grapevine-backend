package com.grapevine.backend.purchaserequest;

import com.grapevine.backend.purchaserequest.dto.CreatePurchaseRequestDto;
import com.grapevine.backend.purchaserequest.dto.PurchaseRequestResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/purchase-requests")
@RequiredArgsConstructor
public class PurchaseRequestController {

    private final PurchaseRequestService purchaseRequestService;

    @GetMapping
    public List<PurchaseRequestResponse> findAll() {
        return purchaseRequestService.findAll();
    }

    @PostMapping
    public PurchaseRequestResponse create(@RequestBody CreatePurchaseRequestDto dto) {
        return purchaseRequestService.create(dto);
    }

    @PatchMapping("/{id}/approve")
    public PurchaseRequestResponse approve(@PathVariable Long id) {
        return purchaseRequestService.updateStatus(id, PurchaseRequestStatus.APPROVED);
    }

    @PatchMapping("/{id}/reject")
    public PurchaseRequestResponse reject(@PathVariable Long id) {
        return purchaseRequestService.updateStatus(id, PurchaseRequestStatus.REJECTED);
    }

    @PatchMapping("/{id}/purchase-created")
    public PurchaseRequestResponse markPurchaseCreated(@PathVariable Long id) {
        return purchaseRequestService.markPurchaseCreated(id);
    }
}