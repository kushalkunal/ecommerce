package com.ecommerce.controller;

import com.ecommerce.dto.request.CouponRequest;
import com.ecommerce.dto.response.ApiResponse;
import com.ecommerce.dto.response.CouponValidationResponse;
import com.ecommerce.entity.Coupon;
import com.ecommerce.service.impl.CouponServiceImpl;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/{tenantId}/coupons")
@CrossOrigin(origins = "${app.cors.allowed-origins:http://localhost:3000}", allowCredentials = "true")
@RequiredArgsConstructor
@Tag(name = "Coupons", description = "Coupon/discount code management")
public class CouponController {

    private final CouponServiceImpl couponService;

    @GetMapping("/validate/{code}")
    @SecurityRequirement(name = "Bearer Authentication")
    @Operation(summary = "Validate a coupon code", description = "Returns the discount amount for the given order total")
    public ResponseEntity<ApiResponse<CouponValidationResponse>> validate(
            @PathVariable Long tenantId,
            @PathVariable String code,
            @RequestParam BigDecimal orderTotal) {
        return ResponseEntity.ok(ApiResponse.success("Coupon is valid",
                couponService.validate(tenantId, code, orderTotal)));
    }

    // ── Admin ──────────────────────────────────────────────────────────────

    @GetMapping
    @PreAuthorize("hasRole('TENANT_ADMIN')")
    @SecurityRequirement(name = "Bearer Authentication")
    @Operation(summary = "List all coupons (admin)")
    public ResponseEntity<ApiResponse<List<Coupon>>> getAllCoupons(@PathVariable Long tenantId) {
        return ResponseEntity.ok(ApiResponse.success(couponService.getAllCoupons(tenantId)));
    }

    @PostMapping
    @PreAuthorize("hasRole('TENANT_ADMIN')")
    @SecurityRequirement(name = "Bearer Authentication")
    @Operation(summary = "Create coupon (admin)")
    public ResponseEntity<ApiResponse<Coupon>> createCoupon(
            @PathVariable Long tenantId,
            @Valid @RequestBody CouponRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Coupon created", couponService.createCoupon(tenantId, request)));
    }

    @PatchMapping("/{id}/toggle")
    @PreAuthorize("hasRole('TENANT_ADMIN')")
    @SecurityRequirement(name = "Bearer Authentication")
    @Operation(summary = "Toggle coupon active/inactive (admin)")
    public ResponseEntity<ApiResponse<Coupon>> toggleCoupon(
            @PathVariable Long tenantId,
            @PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(couponService.toggleActive(id)));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('TENANT_ADMIN')")
    @SecurityRequirement(name = "Bearer Authentication")
    @Operation(summary = "Delete coupon (admin)")
    public ResponseEntity<ApiResponse<Void>> deleteCoupon(
            @PathVariable Long tenantId,
            @PathVariable Long id) {
        couponService.deleteCoupon(id);
        return ResponseEntity.ok(ApiResponse.success("Coupon deleted", null));
    }
}
