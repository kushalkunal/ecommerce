package com.ecommerce.config;

import com.ecommerce.entity.User;
import com.ecommerce.security.JwtAuthFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.HandlerMapping;

import java.io.IOException;
import java.util.Map;

/**
 * Per-request tenant resolution and security gate.
 *
 * <h3>Rules</h3>
 * <ol>
 *   <li>Extract the numeric {@code {tenantId}} from the path variable.</li>
 *   <li>Compare it with the {@code tenantId} claim embedded in the JWT
 *       (set by {@link JwtAuthFilter}).  Mismatch → {@code 403}.</li>
 *   <li>Cross-tenant guard: a non-System caller may only access their own tenant.</li>
 *   <li>Store the validated tenantId in {@link TenantContext} so all downstream
 *       repository calls are automatically scoped.</li>
 * </ol>
 *
 * <p>The System user (role = SYSTEM, id = 0) bypasses all tenant checks.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class TenantInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request,
                             HttpServletResponse response,
                             Object handler) throws IOException {

        // ── 1. Extract {tenantId} from resolved URI template variables ────
        @SuppressWarnings("unchecked")
        Map<String, String> pathVars = (Map<String, String>)
                request.getAttribute(HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE);

        String tenantIdStr = (pathVars != null) ? pathVars.get("tenantId") : null;

        if (tenantIdStr == null || tenantIdStr.isBlank()) {
            // No {tenantId} in path (swagger, actuator, /system routes) — no filter
            TenantContext.setCurrentTenantId(null);
            return true;
        }

        Long pathTenantId;
        try {
            pathTenantId = Long.parseLong(tenantIdStr);
        } catch (NumberFormatException e) {
            deny(response, "Invalid tenantId in path: must be a number");
            return false;
        }

        // ── 2. Check roles from the authenticated principal ───────────────
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        boolean isSystem = false;

        if (auth != null && auth.isAuthenticated() && auth.getPrincipal() instanceof User caller) {
            isSystem = caller.getRole() == User.Role.SYSTEM;
        }

        if (isSystem) {
            // System user (id = 0) — global authority, operates without tenant scope
            TenantContext.setCurrentTenantId(TenantContext.SYSTEM_TENANT_ID);
            log.debug("System user — bypassing tenant checks");
            return true;
        }

        // ── 3. JWT tenantId claim must match path tenantId ────────────────
        // JwtAuthFilter stored the tenantId from the JWT as a request attribute.
        // We NEVER trust path input alone — the JWT is the authoritative source.
        Long jwtTenantId = (Long) request.getAttribute(JwtAuthFilter.ATTR_JWT_TENANT_ID);

        if (jwtTenantId != null && !jwtTenantId.equals(pathTenantId)) {
            log.warn("Tenant mismatch: JWT tenantId={} vs path tenantId={} for {}",
                    jwtTenantId, pathTenantId, request.getRequestURI());
            deny(response, "Access denied: token tenant does not match request path");
            return false;
        }

        TenantContext.setCurrentTenantId(pathTenantId);

        // ── 4. Cross-tenant guard ─────────────────────────────────────────
        // A non-System user may only touch their own tenant's data.
        if (auth != null && auth.isAuthenticated() && auth.getPrincipal() instanceof User caller) {
            if (!caller.getTenantId().equals(pathTenantId)) {
                log.warn("Cross-tenant DENIED: user {} (tenant={}) → path tenant={}",
                        caller.getEmail(), caller.getTenantId(), pathTenantId);
                deny(response, "Access denied: you do not belong to this tenant");
                return false;
            }
        }

        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        TenantContext.clear();
    }

    private void deny(HttpServletResponse response, String message) throws IOException {
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write("{\"success\":false,\"message\":\"" + message + "\"}");
    }
}
