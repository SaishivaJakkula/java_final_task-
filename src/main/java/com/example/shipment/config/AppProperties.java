package com.example.shipment.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;
import java.time.ZoneId;

/** Typed view of the {@code app.*} settings, checked at startup so a bad config fails fast. */
@Validated
@ConfigurationProperties(prefix = "app")
public record AppProperties(@Valid @NotNull Jwt jwt, @Valid @NotNull Seed seed, @Valid @NotNull ShipmentRules shipment) {

    public record Jwt(
            @NotBlank(message = "JWT_SECRET must be set")
            @Size(min = 32, message = "JWT secret must be at least 32 characters")
            String secret,
            @NotNull Duration expiration) {
    }

    public record Seed(boolean enabled, boolean demoData, String adminEmail, String adminPassword) {
    }

    public record ShipmentRules(
            @NotNull Duration handlingBuffer,
            @Min(1) @Max(500) int maxPageSize,
            @NotBlank String zone,
            @Min(1) @Max(10000) int maxImportRows) {

        public ZoneId zoneId() {
            return ZoneId.of(zone);
        }
    }
}
