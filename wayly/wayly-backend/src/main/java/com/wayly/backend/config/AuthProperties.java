package com.wayly.backend.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties("wayly.auth")
public record AuthProperties(
        @DefaultValue("") String jwtSecret,
        @DefaultValue("120") int tokenTtlMinutes,
        @DefaultValue("") String adminEmail,
        @DefaultValue("") String adminPassword,
        @DefaultValue("5") int maxFailedLogins,
        @DefaultValue("15") int lockMinutes) {

    // Không để lộ bí mật khi bị in ra log
    @Override
    public String toString() {
        return "AuthProperties[tokenTtlMinutes=" + tokenTtlMinutes + "]";
    }
}
