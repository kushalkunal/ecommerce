package com.ecommerce.config;

/**
 * Thread-local holder for the current tenant ID.
 * Set by TenantInterceptor at the start of every request
 * and cleared in the finally block.
 *
 * <p>Special values:
 * <ul>
 *   <li>{@link #SYSTEM_TENANT_ID} (0) — system/platform context; no tenant filter applied.</li>
 *   <li>{@link #DEFAULT_TENANT_ID} (1) — the default storefront tenant.</li>
 *   <li>{@code null} (not set) — system-level routes without a {tenant} path variable;
 *       no tenant filter applied.</li>
 * </ul>
 */
public final class TenantContext {

    /** Reserved tenant id for the platform System (not a real storefront). */
    public static final Long SYSTEM_TENANT_ID = 0L;
    public static final Long DEFAULT_TENANT_ID = 1L;
    public static final String DEFAULT_TENANT_SLUG = "default";

    private static final ThreadLocal<Long> CURRENT_TENANT = new ThreadLocal<>();

    private TenantContext() {}

    /**
     * Returns the current tenant id, or {@link #DEFAULT_TENANT_ID} if none is set.
     * Prefer {@link #getCurrentTenantIdOrNull()} when you need to detect an unset context.
     */
    public static Long getCurrentTenantId() {
        Long id = CURRENT_TENANT.get();
        return id != null ? id : DEFAULT_TENANT_ID;
    }

    /**
     * Returns the current tenant id exactly as set, or {@code null} if the context
     * was never populated (e.g. system-level routes without a {tenant} path variable).
     */
    public static Long getCurrentTenantIdOrNull() {
        return CURRENT_TENANT.get();
    }

    /** Returns {@code true} when operating in the system/platform context (tenantId = 0). */
    public static boolean isSystemContext() {
        Long id = CURRENT_TENANT.get();
        return id != null && id.equals(SYSTEM_TENANT_ID);
    }

    public static void setCurrentTenantId(Long tenantId) {
        CURRENT_TENANT.set(tenantId);
    }

    public static void clear() {
        CURRENT_TENANT.remove();
    }
}
