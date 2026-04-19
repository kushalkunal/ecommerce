package com.ecommerce.dto.request;

import com.ecommerce.entity.Coupon;
import jakarta.validation.constraints.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class CouponRequest {
    @NotBlank @Size(min = 3, max = 50)
    private String code;

    @NotNull
    private Coupon.DiscountType discountType;

    @NotNull @DecimalMin("0.01")
    private BigDecimal discountValue;

    @DecimalMin("0")
    private BigDecimal minOrderAmount = BigDecimal.ZERO;

    @Min(1)
    private Integer maxUses;

    private LocalDateTime expiresAt;
}
