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
                                - JWT Authentication (register / login / refresh token)
                                - Product Catalog with Redis caching
                                - Shopping Cart management
                                - Order placement and tracking
                                - Role-based access: CUSTOMER and ADMIN
                                
                                **Authentication:**
                                1. Call `POST /api/auth/login` to get a JWT token
                                2. Click **Authorize** button above and paste: `<your_token>`
                                3. All secured endpoints will use it automatically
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
    public GroupedOpenApi v1Apis() {
        return GroupedOpenApi.builder()
                .group("V1")
                .pathsToMatch("/ecom/v1/**")
                .build();
    }

    @Bean
    public GroupedOpenApi allApis() {
        return GroupedOpenApi.builder()
                .group("All")
                .pathsToMatch("/ecom/**")
                .build();
    }
}
