package com.grapevine.backend.warehouse;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class WarehouseService {

    private final WarehouseRepository warehouseRepository;

    public Warehouse create(Warehouse warehouse) {

        warehouse.setActive(true);

        return warehouseRepository.save(warehouse);
    }

    public List<Warehouse> findAll() {

        return warehouseRepository.findAll();
    }
}