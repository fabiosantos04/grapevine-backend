package com.grapevine.backend.purchase;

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

    public PurchaseResponse create(CreatePurchaseRequest request) {

        Supplier supplier = supplierRepository.findById(request.getSupplierId()).orElseThrow();

        BankAccount bankAccount = null;
        if (request.getBankAccountId() != null) {
            bankAccount = bankAccountRepository.findById(request.getBankAccountId()).orElseThrow();
        }

        List<PurchaseDetail> details = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;

        Purchase purchase = Purchase.builder()
                .supplier(supplier)
                .bankAccount(bankAccount)
                .createdAt(LocalDateTime.now())
                .build();

        for (PurchaseItemRequest item : request.getItems()) {
            Product product = productRepository.findById(item.getProductId()).orElseThrow();
            product.setStock(product.getStock() + item.getQuantity());
            productRepository.save(product);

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

        if (bankAccount != null) {
            bankAccount.setBalance(bankAccount.getBalance().subtract(total));
            bankAccountRepository.save(bankAccount);
        }

        Purchase saved = purchaseRepository.save(purchase);

        return toResponse(saved);
    }

    public List<PurchaseResponse> findAll() {
        return purchaseRepository.findAll().stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    private PurchaseResponse toResponse(Purchase p) {
        return PurchaseResponse.builder()
                .id(p.getId())
                .supplierName(p.getSupplier().getName())
                .bankAccountName(p.getBankAccount() != null
                        ? p.getBankAccount().getBank() + " - " + p.getBankAccount().getAccountNumber()
                        : "Sin cuenta asignada")
                .total(p.getTotal())
                .createdAt(p.getCreatedAt())
                .items(p.getDetails().stream()
                        .map(d -> PurchaseItemResponse.builder()
                                .productName(d.getProduct().getName())
                                .quantity(d.getQuantity())
                                .price(d.getPrice())
                                .subtotal(d.getSubtotal())
                                .build())
                        .toList())
                .build();
    }
}