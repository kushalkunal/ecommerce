package com.ecommerce.repository;

import com.ecommerce.entity.Order;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {

    Page<Order> findByUserIdAndTenantId(Long userId, Long tenantId, Pageable pageable);

    Page<Order> findByTenantId(Long tenantId, Pageable pageable);

    long countByTenantId(Long tenantId);

    List<Order> findByStatusAndTenantId(Order.OrderStatus status, Long tenantId);

    Optional<Order> findByIdAndTenantId(Long id, Long tenantId);

    Optional<Order> findByStripePaymentIntentId(String paymentIntentId);

    @Query("SELECT o.status, COUNT(o) FROM Order o WHERE o.tenantId = :tenantId GROUP BY o.status")
    List<Object[]> countGroupByStatusAndTenantId(@Param("tenantId") Long tenantId);

    // ── Legacy (kept for Hibernate filter path / webhook) ─────────────────
    Page<Order> findByUserId(Long userId, Pageable pageable);
    List<Order> findByStatus(Order.OrderStatus status);
    long countByStatus(Order.OrderStatus status);

    @Query("SELECT o.status, COUNT(o) FROM Order o GROUP BY o.status")
    List<Object[]> countGroupByStatus();
}
