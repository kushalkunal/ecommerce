package com.ecommerce.repository;

import com.ecommerce.entity.Review;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ReviewRepository extends JpaRepository<Review, Long> {

    List<Review> findByProductIdAndTenantIdOrderByCreatedAtDesc(Long productId, Long tenantId);

    Optional<Review> findByProductIdAndUserIdAndTenantId(Long productId, Long userId, Long tenantId);

    boolean existsByProductIdAndUserIdAndTenantId(Long productId, Long userId, Long tenantId);

    @Query("SELECT AVG(r.rating) FROM Review r WHERE r.product.id = :productId AND r.tenantId = :tenantId")
    Double findAverageRatingByProductIdAndTenantId(@Param("productId") Long productId,
                                                   @Param("tenantId") Long tenantId);

    @Query("SELECT COUNT(r) FROM Review r WHERE r.product.id = :productId AND r.tenantId = :tenantId")
    long countByProductIdAndTenantId(@Param("productId") Long productId, @Param("tenantId") Long tenantId);

    // ── Legacy ───────────────────────────────────────────────────
    List<Review> findByProductIdOrderByCreatedAtDesc(Long productId);
    Optional<Review> findByProductIdAndUserId(Long productId, Long userId);
    boolean existsByProductIdAndUserId(Long productId, Long userId);

    @Query("SELECT AVG(r.rating) FROM Review r WHERE r.product.id = :productId")
    Double findAverageRatingByProductId(@Param("productId") Long productId);

    @Query("SELECT COUNT(r) FROM Review r WHERE r.product.id = :productId")
    long countByProductId(@Param("productId") Long productId);
}
