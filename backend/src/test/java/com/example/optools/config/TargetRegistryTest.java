package com.example.optools.config;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

class TargetRegistryTest {

    @Test
    void unreachableTargetIsMarkedUnavailableInsteadOfBlockingStartup() {
        // 用真的 driver 認得的 scheme（mysql）指到一個會被立刻拒絕連線的位址，
        // 才是在測「連不上」；URL scheme 本身沒有對應 driver 是另一種錯誤
        // （設定寫錯，不是 Target 暫時連不上），建構子階段直接失敗是合理的。
        TargetsProperties properties = new TargetsProperties(Map.of(
                "broken", new TargetsProperties.Target("jdbc:mysql://127.0.0.1:1/nonexistent", "user", "pass")));
        TargetRegistry registry = new TargetRegistry(properties);

        assertThatCode(registry::probeConnectivity).doesNotThrowAnyException();

        assertThat(registry.isAvailable("broken")).isFalse();
    }

    @Test
    void unknownTargetIdIsReportedUnavailable() {
        TargetRegistry registry = new TargetRegistry(new TargetsProperties(Map.of()));

        assertThat(registry.isAvailable("never-configured")).isFalse();
    }
}
