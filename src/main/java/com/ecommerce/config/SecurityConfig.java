package com.ecommerce.config;

import com.ecommerce.repository.UserRepository;
import com.ecommerce.security.JwtAuthFilter;
import com.ecommerce.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfigurationSource;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final UserRepository userRepository;
    private final JwtUtil jwtUtil;
    private final CorsConfigurationSource corsConfigurationSource;

    @Bean
    public JwtAuthFilter jwtAuthFilter() {
        return new JwtAuthFilter(jwtUtil, userDetailsService());
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(cors -> cors.configurationSource(corsConfigurationSource))
                .authorizeHttpRequests(auth -> auth
                        // ── Public: auth (login / register / password reset) ──────────────
                        .requestMatchers("/api/*/auth/**").permitAll()
                        // ── Public: system user login (to get SYSTEM JWT) ─────────────────
                        .requestMatchers("/system/auth/login").permitAll()
                        // ── Public: Swagger / actuator ────────────────────────────────────
                        .requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/api-docs/**").permitAll()
                        .requestMatchers("/actuator/health", "/actuator/info").permitAll()
                        // ── Public: Stripe webhook, storefront info, product browsing ──────
                        .requestMatchers("/api/*/payments/webhook").permitAll()
                        .requestMatchers("/api/*/store/info").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/*/products/**").permitAll()
                        // ── SYSTEM only: platform-level tenant management ─────────────────
                        .requestMatchers("/system/**").hasRole("SYSTEM")
                        // ── TENANT_ADMIN only: admin panel within a tenant ────────────────
                        .requestMatchers("/api/*/admin/**").hasRole("TENANT_ADMIN")
                        // ── TENANT_ADMIN only: product write operations ───────────────────
                        .requestMatchers(HttpMethod.POST,   "/api/*/products/**").hasRole("TENANT_ADMIN")
                        .requestMatchers(HttpMethod.PUT,    "/api/*/products/**").hasRole("TENANT_ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/*/products/**").hasRole("TENANT_ADMIN")
                        // ── All other endpoints: must be authenticated ────────────────────
                        .anyRequest().authenticated()
                )
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authenticationProvider(authenticationProvider())
                .addFilterBefore(jwtAuthFilter(), UsernamePasswordAuthenticationFilter.class)
                .build();
    }

    @Bean
    public UserDetailsService userDetailsService() {
        return username -> userRepository.findByEmail(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found: " + username));
    }

    @Bean
    public AuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(userDetailsService());
        provider.setPasswordEncoder(passwordEncoder());
        return provider;
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
