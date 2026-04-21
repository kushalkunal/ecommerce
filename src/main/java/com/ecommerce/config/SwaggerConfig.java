package com.ecommerce.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SwaggerConfig {

    @Bean
    public OpenAPI openAPI() {
        final String securitySchemeName = "Bearer Authentication";

        return new OpenAPI()
                .info(new Info()
                        .title("E-Commerce Platform API")
                        .description("""
                                REST API for E-Commerce Platform.
                                
                                **Features:**
                                - JWT Authentication (register with OTP / login / refresh token)
                                - Multi-tenant storefront support
                                - Product catalog with categories and search
                                - Shopping cart, orders, payments (Stripe)
                                - Wishlist, reviews, coupons
                                
                                **Roles:** `SYSTEM` (platform) · `TENANT_ADMIN` · `USER`
                                
                                **Authentication:**
                                1. `POST /api/{tenantId}/auth/register` → receive OTP by email
                                2. `POST /api/{tenantId}/auth/verify-registration` → get JWT
                                3. Click **Authorize** and paste your token
                                """)
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("E-Commerce Team")
                                .email("support@ecommerce.com"))
                        .license(new License()
                                .name("MIT License")))
                .addSecurityItem(new SecurityRequirement()
                        .addList(securitySchemeName))
                .components(new Components()
                        .addSecuritySchemes(securitySchemeName,
                                new SecurityScheme()
                                        .name(securitySchemeName)
                                        .type(SecurityScheme.Type.HTTP)
                                        .scheme("bearer")
                                        .bearerFormat("JWT")
                                        .description("Paste your JWT access token here")));
    }
    @Bean
    public GroupedOpenApi tenantApis() {
        return GroupedOpenApi.builder()
                .group("Tenant APIs")
                .pathsToMatch("/api/**")
                .build();
    }

    @Bean
    public GroupedOpenApi systemApis() {
        return GroupedOpenApi.builder()
                .group("System APIs")
                .pathsToMatch("/system/**")
                .build();
    }

    @Bean
    public GroupedOpenApi actuatorApis() {
        return GroupedOpenApi.builder()
                .group("Health & Monitoring")
                .pathsToMatch("/actuator/**")
                .build();
    }
}
