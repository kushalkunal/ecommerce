package com.ecommerce.repository;

import com.ecommerce.entity.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {

    long countByTenantId(Long tenantId);

    Page<Product> findByActiveTrueAndTenantId(Long tenantId, Pageable pageable);

    Page<Product> findByCategoryAndActiveTrueAndTenantId(String category, Long tenantId, Pageable pageable);

    @Query("SELECT p FROM Product p WHERE p.tenantId = :tenantId AND p.active = true AND " +
           "(LOWER(p.name) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "LOWER(p.description) LIKE LOWER(CONCAT('%', :keyword, '%')))")
    Page<Product> searchByKeywordAndTenantId(@Param("keyword") String keyword,
                                              @Param("tenantId") Long tenantId,
                                              Pageable pageable);

    @Query("SELECT p FROM Product p WHERE p.tenantId = :tenantId AND p.active = true AND " +
           "p.price BETWEEN :minPrice AND :maxPrice")
    List<Product> findByPriceRangeAndTenantId(@Param("minPrice") BigDecimal minPrice,
                                               @Param("maxPrice") BigDecimal maxPrice,
                                               @Param("tenantId") Long tenantId);

    @Query("SELECT DISTINCT p.category FROM Product p WHERE p.tenantId = :tenantId AND p.active = true")
    List<String> findDistinctCategoryByActiveTrueAndTenantId(@Param("tenantId") Long tenantId);


}
