package com.grapevine.backend.cash;

import com.grapevine.backend.bank.BankAccountRepository;
import com.grapevine.backend.cash.dto.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CashService {

    private final CashRegisterRepository cashRegisterRepository;
    private final CashMovementRepository cashMovementRepository;
    private final BankAccountRepository  bankAccountRepository;

    public CashRegisterResponse open(OpenCashRegisterRequest request) {

        cashRegisterRepository.findByStatus(CashRegisterStatus.OPEN).ifPresent(cash -> {
            throw new RuntimeException("Ya existe una caja abierta");
        });

        CashRegister cashRegister = CashRegister.builder()
                .openingAmount(request.getOpeningAmount())
                .currentBalance(request.getOpeningAmount())
                .status(CashRegisterStatus.OPEN)
                .openedAt(LocalDateTime.now())
                .build();

        return mapResponse(cashRegisterRepository.save(cashRegister));
    }

    public CashRegisterResponse close(CloseCashRegisterRequest request) {

        CashRegister cashRegister = cashRegisterRepository.findByStatus(CashRegisterStatus.OPEN)
                .orElseThrow(() -> new RuntimeException("No hay caja abierta"));

        cashRegister.setStatus(CashRegisterStatus.CLOSED);
        cashRegister.setClosedAt(LocalDateTime.now());
        cashRegister.setClosingAmount(request.getClosingAmount());

        if (request.getBankAccountId() != null) {
            bankAccountRepository.findById(request.getBankAccountId()).ifPresent(account -> {
                account.setBalance(account.getBalance().add(cashRegister.getCurrentBalance()));
                bankAccountRepository.save(account);
            });
        }

        return mapResponse(cashRegisterRepository.save(cashRegister));
    }

    public CashMovementResponse createMovement(CreateCashMovementRequest request) {

        CashRegister cashRegister = cashRegisterRepository.findByStatus(CashRegisterStatus.OPEN)
                .orElseThrow(() -> new RuntimeException("No hay caja abierta"));

        if (request.getType() == MovementType.INCOME) {
            cashRegister.setCurrentBalance(cashRegister.getCurrentBalance().add(request.getAmount()));
        } else {
            cashRegister.setCurrentBalance(cashRegister.getCurrentBalance().subtract(request.getAmount()));
        }

        CashMovement movement = CashMovement.builder()
                .type(request.getType())
                .description(request.getDescription())
                .amount(request.getAmount())
                .createdAt(LocalDateTime.now())
                .cashRegister(cashRegister)
                .build();

        CashMovement savedMovement = cashMovementRepository.save(movement);
        cashRegister.getMovements().add(savedMovement);
        cashRegisterRepository.save(cashRegister);

        return CashMovementResponse.builder()
                .id(savedMovement.getId())
                .type(savedMovement.getType())
                .description(savedMovement.getDescription())
                .amount(savedMovement.getAmount())
                .createdAt(savedMovement.getCreatedAt())
                .build();
    }

    public CashRegisterResponse getCurrentCashRegister() {

        CashRegister cashRegister = cashRegisterRepository.findByStatus(CashRegisterStatus.OPEN)
                .orElseThrow(() -> new RuntimeException("No hay caja abierta"));

        return mapResponse(cashRegister);
    }

    private CashRegisterResponse mapResponse(CashRegister cashRegister) {

        List<CashMovementResponse> movements = cashRegister.getMovements().stream()
                .map(m -> CashMovementResponse.builder()
                        .id(m.getId())
                        .type(m.getType())
                        .description(m.getDescription())
                        .amount(m.getAmount())
                        .createdAt(m.getCreatedAt())
                        .build())
                .toList();

        return CashRegisterResponse.builder()
                .id(cashRegister.getId())
                .openingAmount(cashRegister.getOpeningAmount())
                .closingAmount(cashRegister.getClosingAmount())
                .currentBalance(cashRegister.getCurrentBalance())
                .status(cashRegister.getStatus())
                .openedAt(cashRegister.getOpenedAt())
                .closedAt(cashRegister.getClosedAt())
                .movements(movements)
                .build();
    }
}