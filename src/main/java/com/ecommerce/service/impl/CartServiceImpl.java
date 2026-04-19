package com.ecommerce.service.impl;

import com.ecommerce.dto.request.CartItemRequest;
import com.ecommerce.dto.response.CartResponse;
import com.ecommerce.entity.Cart;
import com.ecommerce.entity.CartItem;
import com.ecommerce.entity.Product;
import com.ecommerce.entity.User;
import com.ecommerce.exception.BusinessException;
import com.ecommerce.exception.ResourceNotFoundException;
import com.ecommerce.repository.CartItemRepository;
import com.ecommerce.repository.CartRepository;
import com.ecommerce.repository.ProductRepository;
import com.ecommerce.repository.UserRepository;
import com.ecommerce.service.CartService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class CartServiceImpl implements CartService {

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;

    @Override
    @Cacheable(value = "cart", key = "#tenantId + ':' + #userId")
    public CartResponse getCart(Long tenantId, Long userId) {
        Cart cart = getOrCreateCart(tenantId, userId);
        return CartResponse.from(cart);
    }

    @Override
    @CacheEvict(value = "cart", key = "#tenantId + ':' + #userId")
    @Transactional
    public CartResponse addItem(Long tenantId, Long userId, CartItemRequest request) {
        Cart cart = getOrCreateCart(tenantId, userId);
        Product product = productRepository.findById(request.getProductId())
                .filter(p -> p.isActive() && p.getTenantId().equals(tenantId))
                .orElseThrow(() -> new ResourceNotFoundException("Product", request.getProductId()));

        if (product.getStockQuantity() < request.getQuantity()) {
            throw new BusinessException("Insufficient stock. Available: " + product.getStockQuantity());
        }

        // Update quantity if item already in cart
        cartItemRepository.findByCartIdAndProductId(cart.getId(), product.getId())
                .ifPresentOrElse(
                        item -> item.setQuantity(item.getQuantity() + request.getQuantity()),
                        () -> {
                            CartItem newItem = CartItem.builder()
                                    .cart(cart)
                                    .product(product)
                                    .quantity(request.getQuantity())
                                    .build();
                            cart.getItems().add(newItem);
                        }
                );

        return CartResponse.from(cartRepository.save(cart));
    }

    @Override
    @CacheEvict(value = "cart", key = "#tenantId + ':' + #userId")
    @Transactional
    public CartResponse updateItem(Long tenantId, Long userId, Long itemId, Integer quantity) {
        Cart cart = getOrCreateCart(tenantId, userId);
        CartItem item = cartItemRepository.findById(itemId)
                .orElseThrow(() -> new ResourceNotFoundException("CartItem", itemId));

        if (!item.getCart().getId().equals(cart.getId())) {
            throw new BusinessException("Cart item does not belong to this user");
        }

        if (quantity <= 0) {
            cart.getItems().remove(item);
            cartItemRepository.delete(item);
        } else {
            if (item.getProduct().getStockQuantity() < quantity) {
                throw new BusinessException("Insufficient stock. Available: " + item.getProduct().getStockQuantity());
            }
            item.setQuantity(quantity);
        }

        return CartResponse.from(cartRepository.save(cart));
    }

    @Override
    @CacheEvict(value = "cart", key = "#tenantId + ':' + #userId")
    @Transactional
    public CartResponse removeItem(Long tenantId, Long userId, Long itemId) {
        Cart cart = getOrCreateCart(tenantId, userId);
        CartItem item = cartItemRepository.findById(itemId)
                .orElseThrow(() -> new ResourceNotFoundException("CartItem", itemId));

        if (!item.getCart().getId().equals(cart.getId())) {
            throw new BusinessException("Cart item does not belong to this user");
        }

        cart.getItems().remove(item);
        cartItemRepository.delete(item);
        return CartResponse.from(cartRepository.save(cart));
    }

    @Override
    @CacheEvict(value = "cart", key = "#tenantId + ':' + #userId")
    @Transactional
    public void clearCart(Long tenantId, Long userId) {
        Cart cart = getOrCreateCart(tenantId, userId);
        cart.getItems().clear();
        cartItemRepository.deleteByCartId(cart.getId());
        cartRepository.save(cart);
    }

    private Cart getOrCreateCart(Long tenantId, Long userId) {
        return cartRepository.findByUserIdAndTenantId(userId, tenantId)
                .orElseGet(() -> {
                    User user = userRepository.findById(userId)
                            .orElseThrow(() -> new ResourceNotFoundException("User", userId));
                    Cart cart = Cart.builder()
                            .user(user)
                            .tenantId(tenantId)
                            .build();
                    return cartRepository.save(cart);
                });
    }
}
