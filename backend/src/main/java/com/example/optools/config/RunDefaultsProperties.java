package com.example.optools.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "ops.defaults")
public record RunDefaultsProperties(int maxAffectedRows, Duration stepTimeout, Duration runTimeoutHardLimit) {
}
