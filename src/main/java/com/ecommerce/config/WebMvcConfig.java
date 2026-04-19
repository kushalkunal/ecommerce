package com.ecommerce.config;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
@RequiredArgsConstructor
public class WebMvcConfig implements WebMvcConfigurer {

    private final TenantInterceptor tenantInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // /api/{tenantId}/** — tenant-scoped endpoints (tenantId is numeric)
        // /system/**         — system endpoints (no tenantId in path; interceptor sets null context)
        registry.addInterceptor(tenantInterceptor)
                .addPathPatterns("/api/**", "/system/**");
    }
}
