package com.ecommerce.service.impl;

import com.ecommerce.dto.request.CouponRequest;
import com.ecommerce.dto.response.CouponValidationResponse;
import com.ecommerce.entity.Coupon;
import com.ecommerce.exception.BusinessException;
import com.ecommerce.exception.ResourceNotFoundException;
import com.ecommerce.repository.CouponRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class CouponServiceImpl {

    private final CouponRepository couponRepository;

    public CouponValidationResponse validate(Long tenantId, String code, BigDecimal orderTotal) {
        Coupon coupon = couponRepository.findByCodeIgnoreCaseAndTenantId(code, tenantId)
                .orElseThrow(() -> new BusinessException("Coupon code '" + code + "' is not valid"));

        if (!coupon.isActive()) {
            throw new BusinessException("This coupon is no longer active");
        }
        if (coupon.getExpiresAt() != null && LocalDateTime.now().isAfter(coupon.getExpiresAt())) {
            throw new BusinessException("This coupon has expired");
        }
        if (coupon.getMaxUses() != null && coupon.getUseCount() >= coupon.getMaxUses()) {
            throw new BusinessException("This coupon has reached its usage limit");
        }
        if (orderTotal.compareTo(coupon.getMinOrderAmount()) < 0) {
            throw new BusinessException("Minimum order amount for this coupon is ₹" + coupon.getMinOrderAmount());
        }

        BigDecimal discount = calculateDiscount(coupon, orderTotal);
        return CouponValidationResponse.from(coupon, orderTotal, discount);
    }

    public BigDecimal calculateDiscountAmount(Long tenantId, String code, BigDecimal orderTotal) {
        return couponRepository.findByCodeIgnoreCaseAndTenantId(code, tenantId)
                .map(c -> calculateDiscount(c, orderTotal))
                .orElse(BigDecimal.ZERO);
    }

    @Transactional
    public void incrementUseCount(Long tenantId, String code) {
        couponRepository.findByCodeIgnoreCaseAndTenantId(code, tenantId).ifPresent(c -> {
            c.setUseCount(c.getUseCount() + 1);
            couponRepository.save(c);
        });
    }

    // ── Admin methods ──────────────────────────────────────────────────────

    public List<Coupon> getAllCoupons(Long tenantId) {
        return couponRepository.findByTenantId(tenantId);
    }

    @Transactional
    public Coupon createCoupon(Long tenantId, CouponRequest request) {
        if (couponRepository.existsByCodeIgnoreCaseAndTenantId(request.getCode(), tenantId)) {
            throw new BusinessException("Coupon code already exists: " + request.getCode());
        }
        Coupon coupon = Coupon.builder()
                .code(request.getCode().toUpperCase())
                .discountType(request.getDiscountType())
                .discountValue(request.getDiscountValue())
                .minOrderAmount(request.getMinOrderAmount() != null ? request.getMinOrderAmount() : BigDecimal.ZERO)
                .maxUses(request.getMaxUses())
                .expiresAt(request.getExpiresAt())
                .active(true)
                .tenantId(tenantId)
                .build();
        return couponRepository.save(coupon);
    }

    @Transactional
    public Coupon toggleActive(Long id) {
        Coupon coupon = couponRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Coupon", id));
        coupon.setActive(!coupon.isActive());
        return couponRepository.save(coupon);
    }

    @Transactional
    public void deleteCoupon(Long id) {
        couponRepository.deleteById(id);
    }

    // ── Private helpers ────────────────────────────────────────────────────

    private BigDecimal calculateDiscount(Coupon coupon, BigDecimal orderTotal) {
        BigDecimal discount;
        if (coupon.getDiscountType() == Coupon.DiscountType.PERCENTAGE) {
            discount = orderTotal.multiply(coupon.getDiscountValue())
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        } else {
            discount = coupon.getDiscountValue().min(orderTotal);
        }
        return discount.setScale(2, RoundingMode.HALF_UP);
    }
}
