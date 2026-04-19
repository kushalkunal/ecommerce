package com.ecommerce.controller;

import com.ecommerce.dto.request.CartItemRequest;
import com.ecommerce.dto.response.ApiResponse;
import com.ecommerce.dto.response.CartResponse;
import com.ecommerce.entity.User;
import com.ecommerce.service.CartService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/{tenantId}/cart")
@CrossOrigin(origins = "${app.cors.allowed-origins:http://localhost:3000}", allowCredentials = "true")

@RequiredArgsConstructor
@Tag(name = "Cart", description = "Shopping cart — requires authentication")
@SecurityRequirement(name = "Bearer Authentication")
public class CartController {

    private final CartService cartService;

    @GetMapping
    @Operation(summary = "View my cart", description = "Returns the current user's cart with all items and total price")
    public ResponseEntity<ApiResponse<CartResponse>> getCart(
            @PathVariable Long tenantId,
            @AuthenticationPrincipal User user) {
        return ResponseEntity.ok(ApiResponse.success(cartService.getCart(tenantId, user.getId())));
    }

    @PostMapping("/items")
    @Operation(summary = "Add item to cart", description = "Adds a product to cart. If product already in cart, quantity is increased.")
    public ResponseEntity<ApiResponse<CartResponse>> addItem(
            @PathVariable Long tenantId,
            @AuthenticationPrincipal User user,
            @Valid @RequestBody CartItemRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Item added to cart", cartService.addItem(tenantId, user.getId(), request)));
    }

    @PutMapping("/items/{itemId}")
    @Operation(summary = "Update item quantity", description = "Set quantity=0 to remove the item")
    public ResponseEntity<ApiResponse<CartResponse>> updateItem(
            @PathVariable Long tenantId,
            @AuthenticationPrincipal User user,
            @Parameter(description = "Cart item ID") @PathVariable Long itemId,
            @Parameter(description = "New quantity (0 to remove)") @RequestParam Integer quantity) {
        return ResponseEntity.ok(ApiResponse.success("Cart updated", cartService.updateItem(tenantId, user.getId(), itemId, quantity)));
    }

    @DeleteMapping("/items/{itemId}")
    @Operation(summary = "Remove item from cart")
    public ResponseEntity<ApiResponse<CartResponse>> removeItem(
            @PathVariable Long tenantId,
            @AuthenticationPrincipal User user,
            @PathVariable Long itemId) {
        return ResponseEntity.ok(ApiResponse.success("Item removed", cartService.removeItem(tenantId, user.getId(), itemId)));
    }

    @DeleteMapping
    @Operation(summary = "Clear entire cart")
    public ResponseEntity<ApiResponse<Void>> clearCart(
            @PathVariable Long tenantId,
            @AuthenticationPrincipal User user) {
        cartService.clearCart(tenantId, user.getId());
        return ResponseEntity.ok(ApiResponse.success("Cart cleared", null));
    }
}
