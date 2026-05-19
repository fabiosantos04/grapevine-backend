package com.grapevine.backend.cash;

import com.grapevine.backend.cash.dto.*;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/cash")
@RequiredArgsConstructor
public class CashController {

    private final CashService cashService;

    @PostMapping("/open")
    public CashRegisterResponse open(
            @RequestBody OpenCashRegisterRequest request
    ) {

        return cashService.open(request);
    }

    @PostMapping("/close")
    public CashRegisterResponse close( @RequestBody CloseCashRegisterRequest request ) {

        return cashService.close(request);
    }

    @PostMapping("/movement")
    public CashMovementResponse createMovement(
            @RequestBody CreateCashMovementRequest request
    ) {

        return cashService.createMovement(request);
    }

    @GetMapping("/current")
    public CashRegisterResponse current() {

        return cashService.getCurrentCashRegister();
    }
}