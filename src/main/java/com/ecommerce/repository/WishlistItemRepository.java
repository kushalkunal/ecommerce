package com.ecommerce.repository;

import com.ecommerce.entity.WishlistItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface WishlistItemRepository extends JpaRepository<WishlistItem, Long> {

    List<WishlistItem> findByUserIdAndTenantId(Long userId, Long tenantId);

    Optional<WishlistItem> findByUserIdAndProductIdAndTenantId(Long userId, Long productId, Long tenantId);

    boolean existsByUserIdAndProductIdAndTenantId(Long userId, Long productId, Long tenantId);

    void deleteByUserIdAndProductIdAndTenantId(Long userId, Long productId, Long tenantId);

    @Query("SELECT wi.product.id FROM WishlistItem wi WHERE wi.user.id = :userId AND wi.tenantId = :tenantId")
    List<Long> findProductIdsByUserIdAndTenantId(@Param("userId") Long userId, @Param("tenantId") Long tenantId);

    // ── Legacy ───────────────────────────────────────────────────
    List<WishlistItem> findByUserId(Long userId);
    Optional<WishlistItem> findByUserIdAndProductId(Long userId, Long productId);
    boolean existsByUserIdAndProductId(Long userId, Long productId);
    void deleteByUserIdAndProductId(Long userId, Long productId);

    @Query("SELECT wi.product.id FROM WishlistItem wi WHERE wi.user.id = :userId")
    List<Long> findProductIdsByUserId(@Param("userId") Long userId);
}
