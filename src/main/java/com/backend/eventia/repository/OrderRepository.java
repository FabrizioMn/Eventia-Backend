package com.backend.eventia.repository;

import com.backend.eventia.model.Order;
import com.backend.eventia.model.enums.OrderStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long> {

    // Bloquea la orden para evitar reembolsos concurrentes sobre la misma compra.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT o FROM Order o WHERE o.id = :id")
    Optional<Order> findWithLockById(@Param("id") Long id);

    // Consultas del modulo Admin

    @Query("SELECT COALESCE(SUM(o.totalAmount), 0) FROM Order o WHERE o.paymentStatus = com.backend.eventia.model.enums.OrderStatus.PAID")
    double sumTotalRevenue();

    @Query("SELECT COALESCE(SUM(o.totalAmount), 0) FROM Order o WHERE o.paymentStatus = com.backend.eventia.model.enums.OrderStatus.PAID AND o.createdAt >= :start AND o.createdAt < :end")
    double sumTotalRevenueBetween(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    long countByPaymentStatus(OrderStatus paymentStatus);

    long countByPaymentStatusAndCreatedAtBetween(OrderStatus paymentStatus, LocalDateTime start, LocalDateTime end);

    long countByCreatedAtBetween(LocalDateTime start, LocalDateTime end);

    List<Order> findAllByOrderByCreatedAtAsc();
}
