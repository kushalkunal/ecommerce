package com.ecommerce.controller;

import com.ecommerce.dto.request.LoginRequest;
import com.ecommerce.dto.response.ApiResponse;
import com.ecommerce.dto.response.AuthResponse;
import com.ecommerce.entity.User;
import com.ecommerce.exception.BusinessException;
import com.ecommerce.repository.UserRepository;
import com.ecommerce.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Public login endpoint for the platform System user.
 *
 * <p>Flow:
 * <ol>
 *   <li>POST /system/auth/login  → get SYSTEM JWT (this endpoint, no auth needed)</li>
 *   <li>POST /system/tenants     → create a tenant (requires SYSTEM JWT)</li>
 *   <li>POST /api/{tenantId}/auth/register → register a tenant user</li>
 *   <li>POST /api/{tenantId}/auth/login    → tenant user login</li>
 * </ol>
 */
@RestController
@RequestMapping("/system/auth")
@RequiredArgsConstructor
@Tag(name = "System Auth", description = "Platform system login — returns a SYSTEM-role JWT")
public class SystemAuthController {

    /** System user lives at tenantId = 0 */
    private static final long SYSTEM_TENANT_ID = 0L;

    private final AuthService    authService;
    private final UserRepository userRepository;

    @PostMapping("/login")
    @Operation(
        summary = "System login",
        description = "Authenticate as the platform system user. " +
                      "Returns a JWT with ROLE_SYSTEM, which is required to call /system/** endpoints " +
                      "(create tenants, manage users across tenants, etc.).\n\n" +
                      "Default credentials (change in production): system@platform.internal / System@Internal#0"
    )
    public ResponseEntity<ApiResponse<AuthResponse>> systemLogin(
            @Valid @RequestBody LoginRequest request) {

        // Verify the account exists and actually holds the SYSTEM role before delegating
        User systemUser = userRepository.findByEmailAndTenantId(request.getEmail(), SYSTEM_TENANT_ID)
                .orElseThrow(() -> new BusinessException("Invalid system credentials"));

        if (systemUser.getRole() != User.Role.SYSTEM) {
            throw new BusinessException("Invalid system credentials");
        }

        AuthResponse token = authService.login(SYSTEM_TENANT_ID, request);
        return ResponseEntity.ok(ApiResponse.success("System login successful", token));
    }
}
