package com.grapevine.backend.supplier;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class SupplierService {

    private final SupplierRepository supplierRepository;

    public Supplier create(Supplier supplier) {

        supplier.setActive(true);

        return supplierRepository.save(supplier);
    }

    public List<Supplier> findAll() {

        return supplierRepository.findAll();
    }
}