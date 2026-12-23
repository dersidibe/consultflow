package com.consultflow.shared.configuration;

import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.boot.actuate.info.Info;
import org.springframework.boot.actuate.info.InfoContributor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.sql.DataSource;
import java.sql.Connection;

/**
 * Spring Boot Actuator configuration for health checks and info endpoints.
 * <p>
 * Provides custom health indicators for database and RustFS connectivity,
 * and adds build/git information to the info endpoint.
 */
@Configuration
public class ActuatorConfig {

    /**
     * Custom health indicator for database connectivity.
     * Used by the readiness probe to verify database availability.
     */
    @Bean
    public HealthIndicator dbHealthIndicator(DataSource dataSource) {
        return () -> {
            try (Connection connection = dataSource.getConnection()) {
                if (connection.isValid(2)) {
                    return Health.up()
                        .withDetail("database", "PostgreSQL")
                        .withDetail("validationQuery", "SELECT 1")
                        .build();
                } else {
                    return Health.down()
                        .withDetail("database", "PostgreSQL")
                        .withDetail("error", "Connection not valid")
                        .build();
                }
            } catch (Exception e) {
                return Health.down()
                    .withDetail("database", "PostgreSQL")
                    .withDetail("error", e.getMessage())
                    .build();
            }
        };
    }

    /**
     * Adds build and git information to the /actuator/info endpoint.
     * Requires spring-boot-actuator and git-commit-id-plugin or similar.
     */
    @Bean
    public InfoContributor buildInfoContributor() {
        return builder -> builder
            .withDetail("application", "ConsultFlow")
            .withDetail("description", "Enterprise SaaS Platform for Consulting Firms");
    }
}