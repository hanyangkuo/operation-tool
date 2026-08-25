package com.example.optools.security;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class AdminDirectoryTest {

    private final AdminDirectory admins = new AdminDirectory(List.of("alice", "Bob"));

    @Test
    void recognisesExactMatch() {
        assertThat(admins.isAdmin("alice")).isTrue();
    }

    @Test
    void matchIsCaseInsensitive() {
        assertThat(admins.isAdmin("ALICE")).isTrue();
        assertThat(admins.isAdmin("bob")).isTrue();
    }

    @Test
    void rejectsUsernameNotOnList() {
        assertThat(admins.isAdmin("eve")).isFalse();
    }

    @Test
    void rejectsNullUsername() {
        assertThat(admins.isAdmin(null)).isFalse();
    }
}
