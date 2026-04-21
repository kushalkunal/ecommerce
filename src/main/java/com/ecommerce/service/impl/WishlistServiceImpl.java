package com.ecommerce.service.impl;

import com.ecommerce.dto.response.WishlistResponse;
import com.ecommerce.entity.Product;
import com.ecommerce.entity.User;
import com.ecommerce.entity.WishlistItem;
import com.ecommerce.exception.BusinessException;
import com.ecommerce.exception.ResourceNotFoundException;
import com.ecommerce.repository.ProductRepository;
import com.ecommerce.repository.UserRepository;
import com.ecommerce.repository.WishlistItemRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class WishlistServiceImpl {

    private final WishlistItemRepository wishlistItemRepository;
    private final UserRepository userRepository;
    private final ProductRepository productRepository;

    public List<WishlistResponse> getWishlist(Long tenantId, Long userId) {
        return wishlistItemRepository.findByUserIdAndTenantId(userId, tenantId)
                .stream().map(WishlistResponse::from).collect(Collectors.toList());
    }

    public List<Long> getWishlistProductIds(Long tenantId, Long userId) {
        return wishlistItemRepository.findProductIdsByUserIdAndTenantId(userId, tenantId);
    }

    @Transactional
    public WishlistResponse addToWishlist(Long tenantId, Long userId, Long productId) {
        if (wishlistItemRepository.existsByUserIdAndProductIdAndTenantId(userId, productId, tenantId)) {
            throw new BusinessException("Product already in wishlist");
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));
        Product product = productRepository.findById(productId)
                .filter(p -> p.isActive() && p.getTenantId().equals(tenantId))
                .orElseThrow(() -> new ResourceNotFoundException("Product", productId));

        WishlistItem item = WishlistItem.builder()
                .user(user)
                .product(product)
                .tenantId(tenantId)
                .build();
        return WishlistResponse.from(wishlistItemRepository.save(item));
    }

    @Transactional
    public void removeFromWishlist(Long tenantId, Long userId, Long productId) {
        if (!wishlistItemRepository.existsByUserIdAndProductIdAndTenantId(userId, productId, tenantId)) {
            throw new ResourceNotFoundException("Wishlist item for product " + productId);
        }
        wishlistItemRepository.deleteByUserIdAndProductIdAndTenantId(userId, productId, tenantId);
    }

    public boolean isWishlisted(Long tenantId, Long userId, Long productId) {
        return wishlistItemRepository.existsByUserIdAndProductIdAndTenantId(userId, productId, tenantId);
    }
}
