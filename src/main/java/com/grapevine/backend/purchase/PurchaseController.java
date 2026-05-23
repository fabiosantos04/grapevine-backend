package com.grapevine.backend.purchase;

import com.grapevine.backend.purchase.dto.CreatePurchaseRequest;
import com.grapevine.backend.purchase.dto.PurchaseResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/purchases")
@RequiredArgsConstructor
public class PurchaseController {

    private final PurchaseService purchaseService;

    @PostMapping
    public PurchaseResponse create(@RequestBody CreatePurchaseRequest request) {
        return purchaseService.create(request);
    }

    @GetMapping
    public List<PurchaseResponse> findAll() {
        return purchaseService.findAll();
    }

    @PutMapping("/{id}")
    public PurchaseResponse update(@PathVariable Long id, @RequestBody CreatePurchaseRequest request) {
        return purchaseService.update(id, request);
    }

    @PatchMapping("/{id}/send")
    public PurchaseResponse send(@PathVariable Long id) {
        return purchaseService.updateStatus(id, PurchaseStatus.SENT);
    }

    @PatchMapping("/{id}/confirm")
    public PurchaseResponse confirm(@PathVariable Long id) {
        return purchaseService.updateStatus(id, PurchaseStatus.CONFIRMED);
    }

    @PatchMapping("/{id}/receive")
    public PurchaseResponse receive(@PathVariable Long id) {
        return purchaseService.updateStatus(id, PurchaseStatus.RECEIVED);
    }

    @PatchMapping("/{id}/pay")
    public PurchaseResponse pay(@PathVariable Long id) {
        return purchaseService.updateStatus(id, PurchaseStatus.PAID);
    }

    @PatchMapping("/{id}/cancel")
    public PurchaseResponse cancel(@PathVariable Long id) {
        return purchaseService.updateStatus(id, PurchaseStatus.CANCELLED);
    }
}