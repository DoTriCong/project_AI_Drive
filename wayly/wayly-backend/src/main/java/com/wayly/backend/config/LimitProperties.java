package com.wayly.backend.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties("wayly.limits")
public record LimitProperties(
        @DefaultValue("10") int perIpPerHour,
        @DefaultValue("200") int globalPerDay) {
}
