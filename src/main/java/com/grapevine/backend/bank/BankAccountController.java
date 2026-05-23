package com.grapevine.backend.bank;

import com.grapevine.backend.bank.dto.BankAccountResponse;
import com.grapevine.backend.bank.dto.CreateBankAccountRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/bank-accounts")
@RequiredArgsConstructor
public class BankAccountController {

    private final BankAccountService bankAccountService;

    @GetMapping
    public List<BankAccountResponse> findAll() {
        return bankAccountService.findAll();
    }

    @PostMapping
    public BankAccountResponse create(@RequestBody CreateBankAccountRequest request) {
        return bankAccountService.create(request);
    }

    @PatchMapping("/{id}/toggle-active")
    public BankAccountResponse toggleActive(@PathVariable Long id) {
        return bankAccountService.toggleActive(id);
    }
}