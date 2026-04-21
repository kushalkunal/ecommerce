package com.ecommerce.config;

import com.ecommerce.repository.UserRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Runs once on startup to sync the system user credentials from application properties.
 *
 * The system user (id=0, tenantId=0) is created by Flyway migration V1.
 * This initializer keeps its email and password in sync with the configured values,
 * so credentials can be rotated without touching the database directly.
 *
 * <p>Configure via:
 * <pre>
 *   system.email=system@platform.internal
 *   system.password=System@Internal#0
 * </pre>
 */
@Component
@Slf4j
public class DataInitializer implements ApplicationRunner {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Value("${system.email:system@platform.internal}")
    private String systemEmail;

    @Value("${system.password:System@Internal#0}")
    private String systemPassword;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        syncSystemUser();
    }

    /**
     * Finds the system user (id=0, tenantId=0) and updates its email + password
     * from the configured properties.  This is idempotent and safe to run every restart.
     */
    private void syncSystemUser() {
        userRepository.findByIdAndTenantId(0L, 0L).ifPresentOrElse(
            user -> {
                user.setEmail(systemEmail);
                user.setPassword(passwordEncoder.encode(systemPassword));
                userRepository.save(user);
                log.info("System user synced → email: {}", systemEmail);
            },
            () -> log.warn(
                "System user (id=0, tenantId=0) not found — " +
                "ensure Flyway migration V8 ran successfully")
        );
    }
}
