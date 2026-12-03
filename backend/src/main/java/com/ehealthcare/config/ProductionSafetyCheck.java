package com.ehealthcare.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Only active when SPRING_PROFILES_ACTIVE=prod (set this on Railway / Render).
 * The app refuses to start if the easy-to-guess development defaults are still in use,
 * so nobody can deploy it with a public JWT secret or admin123 by accident.
 */
@Component
@Profile("prod")
public class ProductionSafetyCheck {

    public ProductionSafetyCheck(@Value("${app.jwt.secret}") String jwtSecret,
                                 @Value("${app.admin.password}") String adminPassword,
                                 @Value("${spring.datasource.password}") String dbPassword,
                                 @Value("${app.seed.demo}") boolean seedDemo) {
        if (jwtSecret.startsWith("change-this-secret")) {
            throw new IllegalStateException("Production start blocked: set the JWT_SECRET environment variable to a long random value");
        }
        if ("admin123".equals(adminPassword)) {
            throw new IllegalStateException("Production start blocked: set the ADMIN_PASSWORD environment variable");
        }
        if (seedDemo) {
            throw new IllegalStateException("Production start blocked: set SEED_DEMO=false (demo doctors use the known password doctor123)");
        }
        if ("root".equals(dbPassword)) {
            throw new IllegalStateException("Production start blocked: set the DB_PASSWORD environment variable");
        }
    }
}
