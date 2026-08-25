package com.example.optools.web;

import com.example.optools.exec.FakeTargetSessionFactory;
import com.example.optools.exec.TargetSessionFactory;
import com.example.optools.security.AdminAwareOidcUserService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.oidcLogin;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
class RunControllerTest {

    @TestConfiguration
    static class FakeTargetSessionFactoryConfig {
        @Bean
        @Primary
        TargetSessionFactory fakeTargetSessionFactory() {
            return new FakeTargetSessionFactory();
        }
    }

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private TargetSessionFactory targetSessionFactory;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private MockMvc mockMvc;
    private FakeTargetSessionFactory fake;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        fake = (FakeTargetSessionFactory) targetSessionFactory;
        fake.reset();
    }

    private static SecurityMockMvcRequestPostProcessors.OidcLoginRequestPostProcessor admin() {
        return oidcLogin()
                .idToken(token -> token.claim("preferred_username", "alice"))
                .authorities(new SimpleGrantedAuthority(AdminAwareOidcUserService.ADMIN_AUTHORITY));
    }

    private String requestBody(Map<String, String> parameters) throws Exception {
        return objectMapper.writeValueAsString(new ExecuteRequest(parameters));
    }

    @Test
    void affectedRowsWithinLimitCommits() throws Exception {
        fake.willReturnAffectedRows(1);

        mockMvc.perform(post("/api/tasks/unlock-member-account/run")
                        .with(admin())
                        .with(SecurityMockMvcRequestPostProcessors.csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody(Map.of("memberId", "123"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUCCESS"))
                .andExpect(jsonPath("$.steps[0].status").value("COMMITTED"))
                .andExpect(jsonPath("$.steps[0].affectedRows").value(1));

        assertThat(fake.opens).extracting(FakeTargetSessionFactory.OpenCall::targetId).containsExactly("member-mysql");
        assertThat(fake.committedTargets).containsExactly("member-mysql");
        assertThat(fake.rolledBackTargets).isEmpty();

        Map<String, String> boundParams = fake.executes.get(0).statement().parameters();
        assertThat(boundParams).containsEntry("memberId", "123");
        assertThat(boundParams).containsKeys("operator", "runId", "now");
        assertThat(boundParams.get("operator")).isEqualTo("alice");
    }

    @Test
    void affectedRowsOverLimitRollsBack() throws Exception {
        fake.willReturnAffectedRows(5);

        mockMvc.perform(post("/api/tasks/unlock-member-account/run")
                        .with(admin())
                        .with(SecurityMockMvcRequestPostProcessors.csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody(Map.of("memberId", "123"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FAILED"))
                .andExpect(jsonPath("$.steps[0].status").value("ROLLED_BACK"))
                .andExpect(jsonPath("$.steps[0].affectedRows").value(5));

        assertThat(fake.rolledBackTargets).containsExactly("member-mysql");
        assertThat(fake.committedTargets).isEmpty();
    }

    @Test
    void databaseErrorFailsTheStepAndSurfacesTheRawMessage() throws Exception {
        fake.willThrow("ORA-00001: unique constraint violated");

        mockMvc.perform(post("/api/tasks/unlock-member-account/run")
                        .with(admin())
                        .with(SecurityMockMvcRequestPostProcessors.csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody(Map.of("memberId", "123"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FAILED"))
                .andExpect(jsonPath("$.steps[0].status").value("FAILED"))
                .andExpect(jsonPath("$.steps[0].errorMessage").value("ORA-00001: unique constraint violated"));

        assertThat(fake.rolledBackTargets).containsExactly("member-mysql");
    }

    @Test
    void missingRequiredParameterIsRejectedBeforeTouchingTheFake() throws Exception {
        mockMvc.perform(post("/api/tasks/unlock-member-account/run")
                        .with(admin())
                        .with(SecurityMockMvcRequestPostProcessors.csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody(Map.of())))
                .andExpect(status().isBadRequest());

        assertThat(fake.opens).isEmpty();
    }

    @Test
    void requestWithoutCsrfTokenIsRejected() throws Exception {
        mockMvc.perform(post("/api/tasks/unlock-member-account/run")
                        .with(admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody(Map.of("memberId", "123"))))
                .andExpect(status().isForbidden());
    }
}
