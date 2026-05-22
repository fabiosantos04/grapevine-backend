package com.grapevine.backend.cash;

import com.grapevine.backend.cash.dto.*;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/cash")
@RequiredArgsConstructor
public class CashController {

    private final CashService cashService;

    @PostMapping("/open")
    public CashRegisterResponse open(@RequestBody OpenCashRegisterRequest request) {
        return cashService.open(request);
    }

    @PostMapping("/close")
    public CashRegisterResponse close(@RequestBody CloseCashRegisterRequest request) {
        return cashService.close(request);
    }

    @PostMapping("/movement")
    public CashMovementResponse createMovement(@RequestBody CreateCashMovementRequest request) {
        return cashService.createMovement(request);
    }

    @GetMapping("/current")
    public CashRegisterResponse getCurrent() {
        return cashService.getCurrentCashRegister();
    }

    @GetMapping("/movements/pending")
    public List<CashMovementResponse> getPending() {
        return cashService.getPendingMovements();
    }

    @PatchMapping("/movements/{id}/approve")
    public CashMovementResponse approve(@PathVariable Long id) {
        return cashService.updateMovementStatus(id, MovementStatus.APPROVED);
    }

    @PatchMapping("/movements/{id}/reject")
    public CashMovementResponse reject(@PathVariable Long id) {
        return cashService.updateMovementStatus(id, MovementStatus.REJECTED);
    }
}