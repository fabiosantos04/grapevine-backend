package com.grapevine.backend.supplier;

import com.grapevine.backend.audit.AuditLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class SupplierService {

    private final SupplierRepository supplierRepository;
    private final AuditLogService    auditLogService;

    public Supplier create(Supplier supplier) {
        supplier.setActive(true);
        Supplier saved = supplierRepository.save(supplier);

        auditLogService.record("PROVEEDOR_CREADO", "Proveedor creado: " + saved.getName());

        return saved;
    }

    public List<Supplier> findAll() {
        return supplierRepository.findAll();
    }

    public Supplier toggleActive(Long id) {
        Supplier supplier = supplierRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Proveedor no encontrado"));
        supplier.setActive(!supplier.getActive());
        Supplier saved = supplierRepository.save(supplier);

        auditLogService.record("PROVEEDOR_" + (saved.getActive() ? "HABILITADO" : "INHABILITADO"),
                "Proveedor: " + saved.getName());

        return saved;
    }
}