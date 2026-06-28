package com.grapevine.backend.transfer;

import com.grapevine.backend.audit.AuditLogService;
import com.grapevine.backend.product.ProductRepository;
import com.grapevine.backend.transfer.TransferGuideStatus;
import com.grapevine.backend.transfer.TransferType;
import com.grapevine.backend.transfer.dto.*;
import com.grapevine.backend.user.User;
import com.grapevine.backend.warehouse.Warehouse;
import com.grapevine.backend.warehouse.WarehouseRepository;
import com.grapevine.backend.warehouse_stock.WarehouseStock;
import com.grapevine.backend.warehouse_stock.WarehouseStockRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TransferGuideService {

    private final TransferGuideRepository  transferGuideRepository;
    private final ProductRepository        productRepository;
    private final WarehouseRepository      warehouseRepository;
    private final WarehouseStockRepository warehouseStockRepository;
    private final AuditLogService auditLogService;

    public List<TransferGuideResponse> findAll() {
        return transferGuideRepository.findAllByOrderByCreatedAtDesc()
                .stream().map(this::toResponse).toList();
    }

    public TransferGuideResponse findById(Long id) {
        return toResponse(getOrThrow(id));
    }

    public TransferGuideResponse create(CreateTransferGuideRequest request) {
        User user = currentUser();

        TransferGuide guide = TransferGuide.builder()
                .type(request.getType())
                .status(TransferGuideStatus.BORRADOR)
                .originWarehouse(request.getOriginWarehouseId() != null
                        ? warehouseRepository.findById(request.getOriginWarehouseId()).orElse(null)
                        : null)
                .destinationWarehouse(request.getDestinationWarehouseId() != null
                        ? warehouseRepository.findById(request.getDestinationWarehouseId()).orElse(null)
                        : null)
                .description(request.getDescription())
                .createdBy(user.getFullName())
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        if (request.getItems() != null) {
            List<TransferGuideItem> items = request.getItems().stream()
                    .map(i -> TransferGuideItem.builder()
                            .guide(guide)
                            .product(productRepository.findById(i.getProductId())
                                    .orElseThrow(() -> new RuntimeException("Producto no encontrado")))
                            .quantity(i.getQuantity())
                            .build())
                    .toList();
            guide.setItems(items);
        }

        TransferGuide saved = transferGuideRepository.save(guide);
        auditLogService.record("GUIA_CREADA", "Guía #" + saved.getId() + " (" + saved.getType() + ")");
        return toResponse(saved);
    }

    @Transactional
    public TransferGuideResponse update(Long id, CreateTransferGuideRequest request) {
        TransferGuide g = getOrThrow(id);
        assertStatus(g, TransferGuideStatus.BORRADOR);

        g.setType(request.getType());
        g.setOriginWarehouse(request.getOriginWarehouseId() != null
                ? warehouseRepository.findById(request.getOriginWarehouseId()).orElse(null)
                : null);
        g.setDestinationWarehouse(request.getDestinationWarehouseId() != null
                ? warehouseRepository.findById(request.getDestinationWarehouseId()).orElse(null)
                : null);
        g.setDescription(request.getDescription());
        g.setUpdatedAt(LocalDateTime.now());

        g.getItems().clear();

        if (request.getItems() != null) {
            List<TransferGuideItem> items = request.getItems().stream()
                    .map(i -> TransferGuideItem.builder()
                            .guide(g)
                            .product(productRepository.findById(i.getProductId())
                                    .orElseThrow(() -> new RuntimeException("Producto no encontrado")))
                            .quantity(i.getQuantity())
                            .build())
                    .toList();
            g.getItems().addAll(items);
        }

        TransferGuide saved = transferGuideRepository.save(g);
        auditLogService.record("GUIA_ACTUALIZADA", "Guía #" + saved.getId() + " editada");
        return toResponse(saved);
    }

    public void delete(Long id) {
        TransferGuide g = getOrThrow(id);
        assertStatus(g, TransferGuideStatus.BORRADOR);
        auditLogService.record("GUIA_ELIMINADA", "Guía #" + g.getId() + " eliminada");
        transferGuideRepository.delete(g);
    }

    public TransferGuideResponse prepare(Long id) {
        TransferGuide g = getOrThrow(id);
        assertStatus(g, TransferGuideStatus.BORRADOR);
        g.setStatus(TransferGuideStatus.PREPARANDO);
        g.setUpdatedAt(LocalDateTime.now());
        return toResponse(transferGuideRepository.save(g));
    }

    @Transactional
    public TransferGuideResponse dispatch(Long id) {
        TransferGuide g = getOrThrow(id);
        assertStatus(g, TransferGuideStatus.PREPARANDO);

        if (g.getOriginWarehouse() != null) {
            deductStockFromOrigin(g);
        }

        g.setStatus(TransferGuideStatus.EN_TRANSITO);
        g.setUpdatedAt(LocalDateTime.now());
        auditLogService.record("GUIA_" + g.getStatus(), "Guía #" + g.getId() + " → " + g.getStatus());
        return toResponse(transferGuideRepository.save(g));
    }

    @Transactional
    public TransferGuideResponse deliver(Long id) {
        TransferGuide g = getOrThrow(id);
        if (g.getStatus() != TransferGuideStatus.EN_TRANSITO
                && g.getStatus() != TransferGuideStatus.INCIDENCIA) {
            throw new RuntimeException("Estado inválido para marcar como entregado");
        }

        if (g.getDestinationWarehouse() != null) {
            addStockToDestination(g);
        }

        g.setStatus(TransferGuideStatus.ENTREGADO);
        g.setUpdatedAt(LocalDateTime.now());
        auditLogService.record("GUIA_" + g.getStatus(), "Guía #" + g.getId() + " → " + g.getStatus());
        return toResponse(transferGuideRepository.save(g));
    }

    public TransferGuideResponse reportIncident(Long id, IncidentRequest request) {
        TransferGuide g = getOrThrow(id);
        assertStatus(g, TransferGuideStatus.EN_TRANSITO);
        g.setStatus(TransferGuideStatus.INCIDENCIA);
        g.setIncidentReason(request.getReason());
        g.setIncidentEvidenceUrl(request.getEvidenceUrl());
        g.setStockRecoverable(request.getStockRecoverable());
        g.setUpdatedAt(LocalDateTime.now());
        auditLogService.record("GUIA_" + g.getStatus(), "Guía #" + g.getId() + " → " + g.getStatus());
        return toResponse(transferGuideRepository.save(g));
    }

    public TransferGuideResponse resume(Long id) {
        TransferGuide g = getOrThrow(id);
        assertStatus(g, TransferGuideStatus.INCIDENCIA);
        g.setStatus(TransferGuideStatus.EN_TRANSITO);
        g.setUpdatedAt(LocalDateTime.now());
        auditLogService.record("GUIA_" + g.getStatus(), "Guía #" + g.getId() + " → " + g.getStatus());
        return toResponse(transferGuideRepository.save(g));
    }

    @Transactional
    public TransferGuideResponse cancel(Long id) {
        TransferGuide g = getOrThrow(id);
        assertStatus(g, TransferGuideStatus.INCIDENCIA);

        if (Boolean.TRUE.equals(g.getStockRecoverable())
                && g.getOriginWarehouse() != null) {
            restoreStockToOrigin(g);
        }

        g.setStatus(TransferGuideStatus.CANCELADO);
        g.setUpdatedAt(LocalDateTime.now());
        auditLogService.record("GUIA_" + g.getStatus(), "Guía #" + g.getId() + " → " + g.getStatus());
        return toResponse(transferGuideRepository.save(g));
    }

    private void deductStockFromOrigin(TransferGuide g) {
        Warehouse origin = g.getOriginWarehouse();
        for (TransferGuideItem item : g.getItems()) {
            WarehouseStock ws = warehouseStockRepository
                    .findByWarehouseAndProduct(origin, item.getProduct())
                    .orElseThrow(() -> new RuntimeException(
                            "Stock insuficiente en origen para: " + item.getProduct().getName()));
            if (ws.getStock() < item.getQuantity()) {
                throw new RuntimeException(
                        "Stock insuficiente para: " + item.getProduct().getName()
                        + " (disponible: " + ws.getStock() + ")");
            }
            ws.setStock(ws.getStock() - item.getQuantity());
            warehouseStockRepository.save(ws);
            recalcProductStock(item.getProduct());
        }
    }

    private void addStockToDestination(TransferGuide g) {
        Warehouse dest = g.getDestinationWarehouse();
        for (TransferGuideItem item : g.getItems()) {
            WarehouseStock ws = warehouseStockRepository
                    .findByWarehouseAndProduct(dest, item.getProduct())
                    .orElse(WarehouseStock.builder()
                            .warehouse(dest)
                            .product(item.getProduct())
                            .stock(0)
                            .build());
            ws.setStock(ws.getStock() + item.getQuantity());
            warehouseStockRepository.save(ws);
            recalcProductStock(item.getProduct());
        }
    }

    private void restoreStockToOrigin(TransferGuide g) {
        Warehouse origin = g.getOriginWarehouse();
        for (TransferGuideItem item : g.getItems()) {
            WarehouseStock ws = warehouseStockRepository
                    .findByWarehouseAndProduct(origin, item.getProduct())
                    .orElse(WarehouseStock.builder()
                            .warehouse(origin)
                            .product(item.getProduct())
                            .stock(0)
                            .build());
            ws.setStock(ws.getStock() + item.getQuantity());
            warehouseStockRepository.save(ws);
            recalcProductStock(item.getProduct());
        }
    }

    private void recalcProductStock(com.grapevine.backend.product.Product product) {
        Integer total = warehouseStockRepository.sumStockByProduct(product);
        product.setStock(total != null ? total : 0);
        productRepository.save(product);
    }

    private TransferGuide getOrThrow(Long id) {
        return transferGuideRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Guía no encontrada"));
    }

    private void assertStatus(TransferGuide g, TransferGuideStatus expected) {
        if (g.getStatus() != expected) {
            throw new RuntimeException(
                    "Estado inválido. Se esperaba " + expected + " pero es " + g.getStatus());
        }
    }

    private User currentUser() {
        return (User) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
    }

    private TransferGuideResponse toResponse(TransferGuide g) {
        return TransferGuideResponse.builder()
                .id(g.getId())
                .type(g.getType())
                .status(g.getStatus())
                .originWarehouse(g.getOriginWarehouse() != null
                        ? g.getOriginWarehouse().getName() : "—")
                .originWarehouseId(g.getOriginWarehouse() != null
                        ? g.getOriginWarehouse().getId() : null)
                .destinationWarehouse(g.getDestinationWarehouse() != null
                        ? g.getDestinationWarehouse().getName() : "—")
                .destinationWarehouseId(g.getDestinationWarehouse() != null
                        ? g.getDestinationWarehouse().getId() : null)
                .description(g.getDescription())
                .createdBy(g.getCreatedBy())
                .createdAt(g.getCreatedAt())
                .updatedAt(g.getUpdatedAt())
                .incidentReason(g.getIncidentReason())
                .incidentEvidenceUrl(g.getIncidentEvidenceUrl())
                .stockRecoverable(g.getStockRecoverable())
                .items(g.getItems() != null ? g.getItems().stream()
                        .map(i -> TransferGuideItemResponse.builder()
                                .productId(i.getProduct().getId())
                                .productName(i.getProduct().getName())
                                .quantity(i.getQuantity())
                                .build())
                        .toList() : List.of())
                .build();
    }
}