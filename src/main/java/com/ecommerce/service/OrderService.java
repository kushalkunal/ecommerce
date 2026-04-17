package com.ecommerce.service;

import com.ecommerce.dto.request.OrderRequest;
import com.ecommerce.dto.response.OrderResponse;
import com.ecommerce.entity.Order;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface OrderService {
    OrderResponse placeOrder(Long userId, OrderRequest request);
    OrderResponse getOrderById(Long userId, Long orderId);
    Page<OrderResponse> getUserOrders(Long userId, Pageable pageable);
    OrderResponse updateOrderStatus(Long orderId, Order.OrderStatus status);
    void cancelOrder(Long userId, Long orderId);
}
