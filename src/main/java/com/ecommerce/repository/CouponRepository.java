package com.ecommerce.repository;

import com.ecommerce.entity.Coupon;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CouponRepository extends JpaRepository<Coupon, Long> {
    Optional<Coupon> findByCodeIgnoreCaseAndTenantId(String code, Long tenantId);
    List<Coupon> findByTenantId(Long tenantId);
    boolean existsByCodeIgnoreCaseAndTenantId(String code, Long tenantId);
    /** Global (no tenant scope) — kept for Hibernate filter path */
    Optional<Coupon> findByCodeIgnoreCase(String code);
}
