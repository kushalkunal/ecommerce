package com.ecommerce.service;

import com.ecommerce.dto.request.CartItemRequest;
import com.ecommerce.dto.response.CartResponse;

public interface CartService {
    CartResponse getCart(Long tenantId, Long userId);
    CartResponse addItem(Long tenantId, Long userId, CartItemRequest request);
    CartResponse updateItem(Long tenantId, Long userId, Long itemId, Integer quantity);
    CartResponse removeItem(Long tenantId, Long userId, Long itemId);
    void clearCart(Long tenantId, Long userId);
}
