package com.example.optools.guard;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AffectedRowsGuardTest {

    @Test
    void allowsWhenBelowLimit() {
        assertThat(AffectedRowsGuard.isAllowed(0, 1)).isTrue();
    }

    @Test
    void allowsWhenExactlyAtLimit() {
        assertThat(AffectedRowsGuard.isAllowed(1, 1)).isTrue();
    }

    @Test
    void blocksWhenOneOverLimit() {
        assertThat(AffectedRowsGuard.isAllowed(2, 1)).isFalse();
    }

    @Test
    void blocksWhenFarOverLimit() {
        assertThat(AffectedRowsGuard.isAllowed(500_000, 1)).isFalse();
    }

    @Test
    void allowsZeroRowsAgainstZeroLimit() {
        assertThat(AffectedRowsGuard.isAllowed(0, 0)).isTrue();
    }
}
