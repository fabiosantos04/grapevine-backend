package com.grapevine.backend.purchase;

import com.grapevine.backend.audit.AuditLogService;
import com.grapevine.backend.bank.BankAccount;
import com.grapevine.backend.bank.BankAccountRepository;
import com.grapevine.backend.product.Product;
import com.grapevine.backend.product.ProductRepository;
import com.grapevine.backend.purchase.dto.*;
import com.grapevine.backend.supplier.Supplier;
import com.grapevine.backend.supplier.SupplierRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PurchaseService {

    private final PurchaseRepository    purchaseRepository;
    private final ProductRepository     productRepository;
    private final SupplierRepository    supplierRepository;
    private final BankAccountRepository bankAccountRepository;
    private final AuditLogService       auditLogService;

    public PurchaseResponse create(CreatePurchaseRequest request) {
        Supplier supplier = supplierRepository.findById(request.getSupplierId()).orElseThrow();

        BankAccount bankAccount = null;
        if (request.getBankAccountId() != null) {
            bankAccount = bankAccountRepository.findById(request.getBankAccountId()).orElseThrow();
        }

        Purchase purchase = new Purchase();
        purchase.setSupplier(supplier);
        purchase.setBankAccount(bankAccount);
        purchase.setStatus(PurchaseStatus.DRAFT);
        purchase.setCreatedAt(LocalDateTime.now());

        List<PurchaseDetail> details = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;

        for (PurchaseItemRequest item : request.getItems()) {
            Product product = productRepository.findById(item.getProductId()).orElseThrow();
            BigDecimal subtotal = item.getPrice().multiply(BigDecimal.valueOf(item.getQuantity()));
            details.add(PurchaseDetail.builder()
                    .purchase(purchase)
                    .product(product)
                    .quantity(item.getQuantity())
                    .price(item.getPrice())
                    .subtotal(subtotal)
                    .build());
            total = total.add(subtotal);
        }

        purchase.setDetails(details);
        purchase.setTotal(total);

        Purchase saved = purchaseRepository.save(purchase);

        auditLogService.record("COMPRA_CREADA",
                "Compra #" + saved.getId() + " a " + supplier.getName() + " por S/ " + saved.getTotal());

        return toResponse(saved);
    }

    public PurchaseResponse update(Long id, CreatePurchaseRequest request) {
        Purchase purchase = purchaseRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Compra no encontrada"));

        if (purchase.getStatus() != PurchaseStatus.DRAFT) {
            throw new RuntimeException("Solo se pueden editar órdenes en borrador");
        }

        Supplier supplier = supplierRepository.findById(request.getSupplierId()).orElseThrow();
        purchase.setSupplier(supplier);

        if (request.getBankAccountId() != null) {
            bankAccountRepository.findById(request.getBankAccountId())
                    .ifPresent(purchase::setBankAccount);
        } else {
            purchase.setBankAccount(null);
        }

        purchase.getDetails().clear();
        purchaseRepository.saveAndFlush(purchase);

        BigDecimal total = BigDecimal.ZERO;

        for (PurchaseItemRequest item : request.getItems()) {
            Product product = productRepository.findById(item.getProductId()).orElseThrow();
            BigDecimal subtotal = item.getPrice().multiply(BigDecimal.valueOf(item.getQuantity()));
            purchase.getDetails().add(PurchaseDetail.builder()
                    .purchase(purchase)
                    .product(product)
                    .quantity(item.getQuantity())
                    .price(item.getPrice())
                    .subtotal(subtotal)
                    .build());
            total = total.add(subtotal);
        }

        purchase.setTotal(total);

        return toResponse(purchaseRepository.save(purchase));
    }

    public List<PurchaseResponse> findAll() {
        return purchaseRepository.findAll().stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    public PurchaseResponse updateStatus(Long id, PurchaseStatus newStatus) {
        Purchase purchase = purchaseRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Compra no encontrada"));

        validateTransition(purchase.getStatus(), newStatus);

        if (newStatus == PurchaseStatus.RECEIVED) {
            for (PurchaseDetail detail : purchase.getDetails()) {
                Product product = detail.getProduct();
                product.setStock(product.getStock() + detail.getQuantity());
                productRepository.save(product);
            }
        }

        if (newStatus == PurchaseStatus.PAID && purchase.getBankAccount() != null) {
            BankAccount account = purchase.getBankAccount();
            account.setBalance(account.getBalance().subtract(purchase.getTotal()));
            bankAccountRepository.save(account);
        }

        purchase.setStatus(newStatus);
        Purchase saved = purchaseRepository.save(purchase);

        auditLogService.record("COMPRA_" + newStatus,
                "Compra #" + saved.getId() + " cambió a estado " + newStatus);

        return toResponse(saved);
    }

    private void validateTransition(PurchaseStatus current, PurchaseStatus next) {
        boolean valid = switch (current) {
            case DRAFT     -> next == PurchaseStatus.SENT      || next == PurchaseStatus.CANCELLED;
            case SENT      -> next == PurchaseStatus.CONFIRMED || next == PurchaseStatus.CANCELLED;
            case CONFIRMED -> next == PurchaseStatus.RECEIVED  || next == PurchaseStatus.CANCELLED;
            case RECEIVED  -> next == PurchaseStatus.PAID;
            default        -> false;
        };

        if (!valid) throw new RuntimeException(
            "Transición inválida: " + current + " → " + next
        );
    }

    private PurchaseResponse toResponse(Purchase p) {
        return PurchaseResponse.builder()
                .id(p.getId())
                .supplierName(p.getSupplier() != null ? p.getSupplier().getName() : "—")
                .bankAccountName(p.getBankAccount() != null
                        ? p.getBankAccount().getBank() + " - " + p.getBankAccount().getAccountNumber()
                        : "Sin cuenta asignada")
                .status(p.getStatus())
                .total(p.getTotal())
                .createdAt(p.getCreatedAt())
                .items(p.getDetails() != null ? p.getDetails().stream()
                        .map(d -> PurchaseItemResponse.builder()
                                .productName(d.getProduct().getName())
                                .quantity(d.getQuantity())
                                .price(d.getPrice())
                                .subtotal(d.getSubtotal())
                                .build())
                        .toList() : List.of())
                .build();
    }
}