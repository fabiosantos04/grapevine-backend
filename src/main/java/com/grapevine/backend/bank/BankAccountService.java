package com.grapevine.backend.bank;

import com.grapevine.backend.bank.dto.BankAccountResponse;
import com.grapevine.backend.bank.dto.CreateBankAccountRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class BankAccountService {

    private final BankAccountRepository bankAccountRepository;

    public List<BankAccountResponse> findAll() {
        return bankAccountRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    public BankAccountResponse create(CreateBankAccountRequest request) {
        BankAccount account = BankAccount.builder()
                .bank(request.getBank())
                .accountNumber(request.getAccountNumber())
                .type(request.getType())
                .currency(request.getCurrency())
                .balance(request.getBalance())
                .active(true)
                .build();

        return toResponse(bankAccountRepository.save(account));
    }

    public BankAccountResponse toggleActive(Long id) {
        BankAccount account = bankAccountRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Cuenta bancaria no encontrada"));
        account.setActive(!account.getActive());
        return toResponse(bankAccountRepository.save(account));
    }

    private BankAccountResponse toResponse(BankAccount a) {
        return BankAccountResponse.builder()
                .id(a.getId())
                .bank(a.getBank())
                .accountNumber(a.getAccountNumber())
                .type(a.getType())
                .currency(a.getCurrency())
                .balance(a.getBalance())
                .active(a.getActive())
                .build();
    }
}