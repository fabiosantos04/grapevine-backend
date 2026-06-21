package com.grapevine.backend.order;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public interface OrderRepository
        extends JpaRepository<Order, Long> {

    @Query("""
        SELECT COALESCE(SUM(o.total), 0)
        FROM Order o
    """)
    BigDecimal getTotalSales();

    @Query("""
        SELECT COALESCE(SUM(o.total), 0)
        FROM Order o
        WHERE o.createdAt BETWEEN :start AND :end
    """)
    BigDecimal getTodaySales(
            LocalDateTime start,
            LocalDateTime end
    );

    List<Order> findByCustomerDocumentOrderByCreatedAtDesc(String customerDocument);

    List<Order> findAllByOrderByCreatedAtDesc();
}