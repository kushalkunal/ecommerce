package com.ecommerce.service;

import com.ecommerce.dto.request.OrderRequest;
import com.ecommerce.dto.response.OrderResponse;
import com.ecommerce.entity.Order;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface OrderService {
    OrderResponse placeOrder(Long tenantId, Long userId, OrderRequest request);
    OrderResponse getOrderById(Long tenantId, Long userId, Long orderId);
    Page<OrderResponse> getUserOrders(Long tenantId, Long userId, Pageable pageable);
    OrderResponse updateOrderStatus(Long tenantId, Long orderId, Order.OrderStatus status);
    void cancelOrder(Long tenantId, Long userId, Long orderId);
}
