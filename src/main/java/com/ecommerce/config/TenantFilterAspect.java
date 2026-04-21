package com.ecommerce.config;

import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.hibernate.Filter;
import org.hibernate.Session;
import org.springframework.stereotype.Component;

/**
 * Automatically enables the Hibernate "tenantFilter" on every repository
 * method call, injecting the current tenant's ID from TenantContext.
 *
 * <p>This means existing repository methods (findAll, findById, etc.) are
 * automatically scoped to the current tenant — no code changes needed.
 *
 * <h3>Bypass rules</h3>
 * <ul>
 *   <li>If {@link TenantContext#getCurrentTenantIdOrNull()} returns {@code null}
 *       (system-level routes without a {@code {tenant}} path variable) the filter
 *       is not applied and the repository sees all tenants' data.
 *       This is intentional for platform-level management operations.</li>
 *   <li>If the tenant id is {@link TenantContext#SYSTEM_TENANT_ID} (0) the filter
 *       is also skipped — the System user has global visibility.</li>
 * </ul>
 */
@Aspect
@Component
@RequiredArgsConstructor
@Slf4j
public class TenantFilterAspect {

    private final EntityManager entityManager;

    @Around("execution(* com.ecommerce.repository.*.*(..))")
    public Object applyTenantFilter(ProceedingJoinPoint pjp) throws Throwable {
        Long tenantId = TenantContext.getCurrentTenantIdOrNull();

        // System/null context: no tenant filter — all data is visible
        if (tenantId == null || tenantId.equals(TenantContext.SYSTEM_TENANT_ID)) {
            log.trace("TenantFilterAspect: bypassing filter (tenantId={})", tenantId);
            return pjp.proceed();
        }

        Session session = entityManager.unwrap(Session.class);

        try {
            Filter filter = session.enableFilter("tenantFilter");
            filter.setParameter("tenantId", tenantId);
        } catch (Exception ignored) {
            // Some repositories touch entities without the filter — ignore safely
        }

        try {
            return pjp.proceed();
        } finally {
            try {
                session.disableFilter("tenantFilter");
            } catch (Exception ignored) {}
        }
    }
}
