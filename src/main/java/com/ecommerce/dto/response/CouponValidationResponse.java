package com.ecommerce.dto.response;

import com.ecommerce.entity.Coupon;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class CouponValidationResponse {
    private String code;
    private String discountType;
    private BigDecimal discountValue;
    private BigDecimal discountAmount;   // actual discount amount for the given total
    private BigDecimal finalAmount;
    private String message;

    public static CouponValidationResponse from(Coupon coupon, BigDecimal orderTotal, BigDecimal discountAmount) {
        return CouponValidationResponse.builder()
                .code(coupon.getCode())
                .discountType(coupon.getDiscountType().name())
                .discountValue(coupon.getDiscountValue())
                .discountAmount(discountAmount)
                .finalAmount(orderTotal.subtract(discountAmount))
                .message("Coupon applied successfully!")
                .build();
    }
}
