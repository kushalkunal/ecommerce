package com.ecommerce.controller;

import com.ecommerce.dto.response.ApiResponse;
import com.ecommerce.entity.Cart;
import com.ecommerce.entity.Tenant;
import com.ecommerce.entity.User;
import com.ecommerce.exception.BusinessException;
import com.ecommerce.exception.ResourceNotFoundException;
import com.ecommerce.repository.CartRepository;
import com.ecommerce.repository.TenantRepository;
import com.ecommerce.repository.UserRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Platform-level system controller.
 *
 * <p>Path: {@code /ecom/v1/system/...}  (no {@code {tenant}} variable)
 * <p>Access: {@code ROLE_SYSTEM} only (the dedicated system user, id = 0).
 *
 * <p>This controller is the highest-authority management interface.
 * It operates without any tenant scoping — the Hibernate tenant filter
 * is not applied here (see {@link com.ecommerce.config.TenantFilterAspect}).
 *
 * <h3>Responsibilities</h3>
 * <ul>
 *   <li>List, create, update, and delete tenants</li>
 *   <li>Toggle tenant active/inactive state</li>
 *   <li>Promote or demote user roles across tenants</li>
 * </ul>
 */
@RestController
@RequestMapping("/system")
@PreAuthorize("hasRole('SYSTEM')")
@RequiredArgsConstructor
@Tag(name = "System", description = "Platform system management — SYSTEM role only (user id = 0)")
@SecurityRequirement(name = "Bearer Authentication")
public class SystemController {

    private static final long SYSTEM_TENANT_ID  = 0L;
    private static final long DEFAULT_TENANT_ID = 1L;

    private final TenantRepository tenantRepository;
    private final UserRepository   userRepository;
    private final CartRepository   cartRepository;
    private final PasswordEncoder  passwordEncoder;

    // ═══════════════════════════════════════════════════════════
    //  Tenant Management
    // ═══════════════════════════════════════════════════════════

    @GetMapping("/tenants")
    @Operation(summary = "List all tenants", description = "Returns every tenant including inactive ones.")
    public ResponseEntity<ApiResponse<List<TenantResponse>>> listTenants() {
        List<TenantResponse> tenants = tenantRepository.findAll().stream()
                .map(this::toResponse).toList();
        return ResponseEntity.ok(ApiResponse.success(tenants));
    }

    @GetMapping("/tenants/{id}")
    @Operation(summary = "Get tenant by ID")
    public ResponseEntity<ApiResponse<TenantResponse>> getTenant(@PathVariable Long id) {
        Tenant tenant = tenantRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Tenant", id));
        return ResponseEntity.ok(ApiResponse.success(toResponse(tenant)));
    }

    @PostMapping("/tenants")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a new tenant / storefront")
    public ResponseEntity<ApiResponse<TenantResponse>> createTenant(
            @Valid @RequestBody TenantCreateRequest request) {
        String slug = request.getSlug().trim().toLowerCase();
        if (tenantRepository.existsBySlug(slug)) {
            throw new BusinessException("Tenant slug already exists: " + slug);
        }
        Tenant tenant = Tenant.builder()
                .name(request.getName().trim())
                .slug(slug)
                .description(request.getDescription())
                .contactEmail(request.getContactEmail())
                .active(true)
                .build();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Tenant created", toResponse(tenantRepository.save(tenant))));
    }

    @PutMapping("/tenants/{id}")
    @Operation(summary = "Update tenant details")
    public ResponseEntity<ApiResponse<TenantResponse>> updateTenant(
            @PathVariable Long id,
            @Valid @RequestBody TenantUpdateRequest request) {
        if (id == SYSTEM_TENANT_ID) {
            throw new BusinessException("Cannot modify the system tenant");
        }
        Tenant tenant = tenantRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Tenant", id));

        if (request.getName() != null)         tenant.setName(request.getName().trim());
        if (request.getDescription() != null)  tenant.setDescription(request.getDescription());
        if (request.getContactEmail() != null) tenant.setContactEmail(request.getContactEmail());

        return ResponseEntity.ok(ApiResponse.success("Tenant updated", toResponse(tenantRepository.save(tenant))));
    }

    @PatchMapping("/tenants/{id}/toggle")
    @Operation(summary = "Toggle tenant active / inactive")
    public ResponseEntity<ApiResponse<TenantResponse>> toggleTenant(@PathVariable Long id) {
        if (id == SYSTEM_TENANT_ID || id == DEFAULT_TENANT_ID) {
            throw new BusinessException("Cannot deactivate the system or default tenant");
        }
        Tenant tenant = tenantRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Tenant", id));
        tenant.setActive(!tenant.isActive());
        return ResponseEntity.ok(ApiResponse.success(
                "Tenant " + (tenant.isActive() ? "activated" : "deactivated"),
                toResponse(tenantRepository.save(tenant))));
    }

    @DeleteMapping("/tenants/{id}")
    @Operation(summary = "Permanently delete a tenant",
               description = "Hard-deletes the tenant and all cascading data. Irreversible.")
    public ResponseEntity<ApiResponse<Void>> deleteTenant(@PathVariable Long id) {
        if (id == SYSTEM_TENANT_ID || id == DEFAULT_TENANT_ID) {
            throw new BusinessException("Cannot delete the system or default tenant");
        }
        Tenant tenant = tenantRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Tenant", id));
        tenantRepository.delete(tenant);
        return ResponseEntity.ok(ApiResponse.success("Tenant deleted", null));
    }

    @PostMapping("/tenants/{tenantId}/admin")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    @Operation(summary = "Create a TENANT_ADMIN for a tenant",
               description = "Creates a new user with TENANT_ADMIN role scoped to the specified tenant. " +
                             "Also provisions an empty cart for the admin. " +
                             "The email must be unique within that tenant.")
    public ResponseEntity<ApiResponse<UserSummary>> createTenantAdmin(
            @PathVariable Long tenantId,
            @Valid @RequestBody CreateAdminRequest request) {
        if (tenantId == SYSTEM_TENANT_ID) {
            throw new BusinessException("Cannot create an admin for the system tenant");
        }
        tenantRepository.findById(tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Tenant", tenantId));

        if (userRepository.findByEmailAndTenantId(request.getEmail(), tenantId).isPresent()) {
            throw new BusinessException("Email already in use within this tenant: " + request.getEmail());
        }

        User admin = User.builder()
                .email(request.getEmail().trim().toLowerCase())
                .password(passwordEncoder.encode(request.getPassword()))
                .firstName(request.getFirstName().trim())
                .lastName(request.getLastName() != null ? request.getLastName().trim() : "")
                .role(User.Role.TENANT_ADMIN)
                .tenantId(tenantId)
                .emailVerified(true)   // system-created admins don't need OTP
                .build();
        admin = userRepository.save(admin);
        cartRepository.save(Cart.builder().user(admin).tenantId(tenantId).build());

        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(
                "Tenant admin created",
                new UserSummary(admin.getId(), admin.getEmail(),
                        admin.getFirstName(), admin.getLastName(),
                        admin.getRole().name(), admin.getTenantId())));
    }

    // ═══════════════════════════════════════════════════════════
    //  Cross-tenant User Management
    // ═══════════════════════════════════════════════════════════

    @GetMapping("/users")
    @Operation(summary = "List all users across all tenants (paginated)")
    public ResponseEntity<ApiResponse<Page<UserSummary>>> listAllUsers(
            @PageableDefault(size = 20) Pageable pageable) {
        Page<UserSummary> users = userRepository.findAll(pageable)
                .map(u -> new UserSummary(u.getId(), u.getEmail(),
                        u.getFirstName(), u.getLastName(),
                        u.getRole().name(), u.getTenantId()));
        return ResponseEntity.ok(ApiResponse.success(users));
    }

    @PutMapping("/users/{userId}/role")
    @Operation(summary = "Assign TENANT_ADMIN or USER role to any user",
               description = "Only the System may grant or revoke TENANT_ADMIN. SYSTEM role can never be assigned to anyone.")
    public ResponseEntity<ApiResponse<Map<String, Object>>> assignRole(
            @PathVariable Long userId,
            @RequestParam User.Role role) {
        if (userId == 0L) {
            throw new BusinessException("Cannot modify the system user");
        }
        if (role == User.Role.SYSTEM) {
            throw new BusinessException("SYSTEM role is reserved exclusively for the platform system user (id = 0)");
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));
        user.setRole(role);
        userRepository.save(user);
        return ResponseEntity.ok(ApiResponse.success("Role assigned",
                Map.of("userId", user.getId(), "email", user.getEmail(), "role", user.getRole())));
    }

    // ═══════════════════════════════════════════════════════════
    //  DTOs
    // ═══════════════════════════════════════════════════════════

    @Data
    public static class TenantCreateRequest {
        @NotBlank               private String name;
        @NotBlank @Size(max=100) private String slug;
        private String description;
        @Email private String contactEmail;
    }

    @Data
    public static class TenantUpdateRequest {
        private String name;
        private String description;
        @Email private String contactEmail;
    }

    @Data
    public static class CreateAdminRequest {
        @NotBlank @Email                 private String email;
        @NotBlank @Size(min = 8, max = 100) private String password;
        @NotBlank                        private String firstName;
        private String lastName;
    }

    public record TenantResponse(Long id, String name, String slug,
                                 String description, String contactEmail, boolean active) {}

    public record UserSummary(Long id, String email, String firstName, String lastName,
                              String role, Long tenantId) {}

    private TenantResponse toResponse(Tenant t) {
        return new TenantResponse(t.getId(), t.getName(), t.getSlug(),
                t.getDescription(), t.getContactEmail(), t.isActive());
    }
}
