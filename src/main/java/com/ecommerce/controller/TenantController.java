package com.ecommerce.controller;

import com.ecommerce.repository.TenantRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Tenant-scoped storefront info endpoint.
 *
 * <p>Tenant management (create/update/delete) is handled exclusively by
 * {@link SystemController} at {@code /system/tenants/**} (SYSTEM role only).
 */
@RestController
@RequestMapping("/api/{tenantId}")
@RequiredArgsConstructor
public class TenantController {

    private final TenantRepository tenantRepository;

    /** Public: returns info about the current storefront (no auth required). */
    @GetMapping("/store/info")
    public ResponseEntity<?> getCurrentTenantInfo(@PathVariable Long tenantId) {
        return tenantRepository.findById(tenantId)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }
}
