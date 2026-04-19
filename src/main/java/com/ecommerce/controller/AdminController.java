package com.ecommerce.controller;

import com.ecommerce.dto.response.ApiResponse;
import com.ecommerce.dto.response.OrderResponse;
import com.ecommerce.dto.response.UserResponse;
import com.ecommerce.entity.Order;
import com.ecommerce.entity.User;
import com.ecommerce.exception.ResourceNotFoundException;
import com.ecommerce.repository.OrderRepository;
import com.ecommerce.repository.ProductRepository;
import com.ecommerce.repository.UserRepository;
import com.ecommerce.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/{tenantId}/admin")
@RequiredArgsConstructor
@PreAuthorize("hasRole('TENANT_ADMIN')")
@Tag(name = "Admin", description = "Tenant-scoped admin — requires TENANT_ADMIN role or above")
@CrossOrigin(origins = "${app.cors.allowed-origins:http://localhost:3000}", allowCredentials = "true")
@SecurityRequirement(name = "Bearer Authentication")
public class AdminController {

    private final UserRepository userRepository;
    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;
    private final OrderService orderService;

    // ── Dashboard Stats ───────────────────────────────────────

    @GetMapping("/dashboard")
    @Operation(summary = "Dashboard stats",
               description = "Returns total users, products, orders and orders grouped by status")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getDashboard(@PathVariable Long tenantId) {
        Map<String, Object> stats = new HashMap<>();
        stats.put("totalUsers",    userRepository.countByTenantId(tenantId));
        stats.put("totalProducts", productRepository.countByTenantId(tenantId));
        stats.put("totalOrders",   orderRepository.countByTenantId(tenantId));

        Map<String, Long> statusCounts = new HashMap<>();
        for (Order.OrderStatus s : Order.OrderStatus.values()) statusCounts.put(s.name(), 0L);
        orderRepository.countGroupByStatusAndTenantId(tenantId)
                .forEach(row -> statusCounts.put(row[0].toString(), (Long) row[1]));
        stats.put("ordersByStatus", statusCounts);

        return ResponseEntity.ok(ApiResponse.success(stats));
    }

    // ── User Management ───────────────────────────────────────

    @GetMapping("/users")
    @Operation(summary = "List all users (paginated)")
    public ResponseEntity<ApiResponse<Page<UserResponse>>> getAllUsers(
            @PathVariable Long tenantId,
            @PageableDefault(size = 20) Pageable pageable) {
        Page<UserResponse> users = userRepository.findByTenantId(tenantId, pageable).map(UserResponse::from);
        return ResponseEntity.ok(ApiResponse.success(users));
    }

    @GetMapping("/users/{userId}")
    @Operation(summary = "Get user by ID")
    public ResponseEntity<ApiResponse<UserResponse>> getUser(
            @PathVariable Long tenantId,
            @PathVariable Long userId) {
        User user = userRepository.findByIdAndTenantId(userId, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));
        return ResponseEntity.ok(ApiResponse.success(UserResponse.from(user)));
    }

    @PutMapping("/users/{userId}/role")
    @Operation(summary = "Change user role", description = "TENANT_ADMIN can set USER role. Assigning TENANT_ADMIN or SYSTEM is not allowed from here.")
    public ResponseEntity<ApiResponse<UserResponse>> changeRole(
            @PathVariable Long tenantId,
            @PathVariable Long userId,
            @RequestParam User.Role role) {
        if (role == User.Role.SYSTEM || role == User.Role.TENANT_ADMIN) {
            return ResponseEntity.status(403)
                    .body(ApiResponse.error("Cannot assign SYSTEM or TENANT_ADMIN role from this endpoint"));
        }
        User user = userRepository.findByIdAndTenantId(userId, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));
        user.setRole(role);
        userRepository.save(user);
        return ResponseEntity.ok(ApiResponse.success("Role updated", UserResponse.from(user)));
    }

    // ── Order Management ──────────────────────────────────────

    @GetMapping("/orders")
    @Operation(summary = "List all orders (paginated)")
    public ResponseEntity<ApiResponse<Page<OrderResponse>>> getAllOrders(
            @PathVariable Long tenantId,
            @PageableDefault(size = 20, sort = "createdAt") Pageable pageable) {
        Page<OrderResponse> orders = orderRepository.findByTenantId(tenantId, pageable).map(OrderResponse::from);
        return ResponseEntity.ok(ApiResponse.success(orders));
    }

    @GetMapping("/orders/status/{status}")
    @Operation(summary = "Get orders by status")
    public ResponseEntity<ApiResponse<List<OrderResponse>>> getOrdersByStatus(
            @PathVariable Long tenantId,
            @PathVariable Order.OrderStatus status) {
        List<OrderResponse> orders = orderRepository.findByStatusAndTenantId(status, tenantId)
                .stream().map(OrderResponse::from).collect(Collectors.toList());
        return ResponseEntity.ok(ApiResponse.success(orders));
    }

    @PutMapping("/orders/{orderId}/status")
    @Operation(summary = "Update order status",
               description = "Valid: PENDING→CONFIRMED, CONFIRMED→SHIPPED, SHIPPED→DELIVERED, any→CANCELLED")
    public ResponseEntity<ApiResponse<OrderResponse>> updateOrderStatus(
            @PathVariable Long tenantId,
            @PathVariable Long orderId,
            @RequestParam Order.OrderStatus status) {
        return ResponseEntity.ok(ApiResponse.success("Status updated",
                orderService.updateOrderStatus(tenantId, orderId, status)));
    }
}
