package com.ecommerce.repository;

import com.ecommerce.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {
    /** Used by Spring Security (loadUserByUsername) — returns across all tenants for auth */
    Optional<User> findByEmail(String email);
    boolean existsByEmail(String email);

    /** Tenant-scoped lookup — use for business operations */
    Optional<User> findByEmailAndTenantId(String email, Long tenantId);
    Optional<User> findByIdAndTenantId(Long id, Long tenantId);
    Page<User> findByTenantId(Long tenantId, Pageable pageable);
    long countByTenantId(Long tenantId);
}
