package com.grapevine.backend.warehouse_stock;

import org.springframework.data.jpa.repository.JpaRepository;

public interface WarehouseStockRepository
        extends JpaRepository<WarehouseStock, Long> {
}