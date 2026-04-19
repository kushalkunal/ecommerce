package com.ecommerce.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.Filter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.time.LocalDateTime;
import java.util.*;

@Entity
@Table(name = "users")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
@Filter(name = "tenantFilter", condition = "tenant_id = :tenantId")
public class User implements UserDetails {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Uniqueness is enforced at DB level as UNIQUE(email, tenant_id) — not single-column unique
    @Column(nullable = false)
    private String email;

    @Column(nullable = false)
    private String password;

    @Column(nullable = false)
    private String firstName;

    @Column(nullable = false)
    private String lastName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role = Role.USER;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    /** Tenant this user belongs to. */
    @Column(nullable = false)
    @Builder.Default
    private Long tenantId = 1L;

    /** False until the user verifies their email via OTP after registration. */
    @Column(nullable = false)
    @Builder.Default
    private boolean emailVerified = false;

    @OneToOne(mappedBy = "user", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private Cart cart;

    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<Order> orders = new ArrayList<>();

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    /**
     * Exactly 3 roles (non-additive — each is a distinct authority):
     *   SYSTEM       → ROLE_SYSTEM  (id = 0, global, manages tenants)
     *   TENANT_ADMIN → ROLE_TENANT_ADMIN  (admin within one tenant)
     *   USER         → ROLE_USER  (regular user within one tenant)
     */
    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return switch (role) {
            case SYSTEM       -> List.of(new SimpleGrantedAuthority("ROLE_SYSTEM"));
            case TENANT_ADMIN -> List.of(new SimpleGrantedAuthority("ROLE_TENANT_ADMIN"));
            default           -> List.of(new SimpleGrantedAuthority("ROLE_USER"));
        };
    }

    @Override public String getPassword() { return password; }
    @Override public String getUsername() { return email; }
    @Override public boolean isAccountNonExpired() { return true; }
    @Override public boolean isAccountNonLocked() { return true; }
    @Override public boolean isCredentialsNonExpired() { return true; }
    @Override public boolean isEnabled() { return true; }

    public enum Role {
        /**
         * Platform-level System (id = 0 only).
         * The only principal that may create, update, or delete tenants.
         * Not scoped to any tenant.
         */
        SYSTEM,
        /** Admin of a single tenant — full control within that tenant. */
        TENANT_ADMIN,
        /** Regular user within a tenant — limited business-logic access. */
        USER
    }
}
