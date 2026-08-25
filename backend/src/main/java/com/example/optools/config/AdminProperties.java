package com.example.optools.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

@ConfigurationProperties(prefix = "ops")
public record AdminProperties(List<String> admins) {

    public AdminProperties {
        admins = admins == null ? List.of() : List.copyOf(admins);
    }
}
