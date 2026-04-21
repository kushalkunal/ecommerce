package com.ecommerce.controller;

import com.ecommerce.dto.request.OrderRequest;
import com.ecommerce.dto.response.ApiResponse;
import com.ecommerce.dto.response.OrderResponse;
import com.ecommerce.entity.Order;
import com.ecommerce.entity.User;
import com.ecommerce.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/{tenantId}/orders")
@CrossOrigin(origins = "${app.cors.allowed-origins:http://localhost:3000}", allowCredentials = "true")

@RequiredArgsConstructor
@Tag(name = "Orders", description = "Place and manage orders — requires authentication")
@SecurityRequirement(name = "Bearer Authentication")
public class OrderController {

    private final OrderService orderService;

    @PostMapping
    @Operation(summary = "Place order",
               description = "Converts the current cart into an order. Cart is cleared after successful placement. Stock is deducted automatically.")
    public ResponseEntity<ApiResponse<OrderResponse>> placeOrder(
            @PathVariable Long tenantId,
            @AuthenticationPrincipal User user,
            @Valid @RequestBody OrderRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Order placed successfully", orderService.placeOrder(tenantId, user.getId(), request)));
    }

    @GetMapping
    @Operation(summary = "My order history", description = "Paginated list of all orders placed by the logged-in user")
    public ResponseEntity<ApiResponse<Page<OrderResponse>>> getMyOrders(
            @PathVariable Long tenantId,
            @AuthenticationPrincipal User user,
            @PageableDefault(size = 10, sort = "createdAt") Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(orderService.getUserOrders(tenantId, user.getId(), pageable)));
    }

    @GetMapping("/{orderId}")
    @Operation(summary = "Get order details")
    public ResponseEntity<ApiResponse<OrderResponse>> getOrder(
            @PathVariable Long tenantId,
            @AuthenticationPrincipal User user,
            @Parameter(description = "Order ID") @PathVariable Long orderId) {
        return ResponseEntity.ok(ApiResponse.success(orderService.getOrderById(tenantId, user.getId(), orderId)));
    }

    @PostMapping("/{orderId}/cancel")
    @Operation(summary = "Cancel order", description = "Only PENDING or CONFIRMED orders can be cancelled. Stock is restored automatically.")
    public ResponseEntity<ApiResponse<Void>> cancelOrder(
            @PathVariable Long tenantId,
            @AuthenticationPrincipal User user,
            @PathVariable Long orderId) {
        orderService.cancelOrder(tenantId, user.getId(), orderId);
        return ResponseEntity.ok(ApiResponse.success("Order cancelled", null));
    }

    @PutMapping("/{orderId}/status")
    @PreAuthorize("hasRole('TENANT_ADMIN')")
    @Operation(summary = "Update order status (TENANT_ADMIN only)",
               description = "Valid transitions: PENDING→CONFIRMED, CONFIRMED→SHIPPED, SHIPPED→DELIVERED. Any→CANCELLED.")
    public ResponseEntity<ApiResponse<OrderResponse>> updateStatus(
            @PathVariable Long tenantId,
            @PathVariable Long orderId,
            @Parameter(description = "New status: CONFIRMED, SHIPPED, DELIVERED, CANCELLED") @RequestParam Order.OrderStatus status) {
        return ResponseEntity.ok(ApiResponse.success("Order status updated", orderService.updateOrderStatus(tenantId, orderId, status)));
    }
}
