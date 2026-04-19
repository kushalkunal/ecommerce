package com.ecommerce.dto.response;

import com.ecommerce.entity.WishlistItem;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class WishlistResponse {
    private Long id;
    private Long productId;
    private String productName;
    private BigDecimal price;
    private BigDecimal discountPercent;
    private String imageUrl;
    private String category;
    private boolean inStock;
    private LocalDateTime addedAt;

    public static WishlistResponse from(WishlistItem item) {
        return WishlistResponse.builder()
                .id(item.getId())
                .productId(item.getProduct().getId())
                .productName(item.getProduct().getName())
                .price(item.getProduct().getPrice())
                .discountPercent(item.getProduct().getDiscountPercent())
                .imageUrl(item.getProduct().getImageUrl())
                .category(item.getProduct().getCategory())
                .inStock(item.getProduct().getStockQuantity() > 0)
                .addedAt(item.getCreatedAt())
                .build();
    }
}
