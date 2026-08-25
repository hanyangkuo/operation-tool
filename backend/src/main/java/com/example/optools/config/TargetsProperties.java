package com.example.optools.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.Map;

@ConfigurationProperties(prefix = "ops")
public record TargetsProperties(Map<String, Target> targets) {

    public TargetsProperties {
        targets = targets == null ? Map.of() : Map.copyOf(targets);
    }

    public record Target(String jdbcUrl, String username, String password) {
    }
}
