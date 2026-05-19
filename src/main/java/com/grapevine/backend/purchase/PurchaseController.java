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
}