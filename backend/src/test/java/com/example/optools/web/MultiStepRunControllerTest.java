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

/**
 * Ticket 05 的 RunControllerTest 只涵蓋單步驟 Task。這裡專門測多步驟：
 * 同一 Target 連續 Step 的連坐、換 Target 的中止與 NOT_RUN、三種 Run 狀態。
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
class MultiStepRunControllerTest {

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
    void secondStepFailureCascadesFirstStepInSameTransactionToRolledBack() throws Exception {
        // reset-user-quota: zero-quota, write-trail，兩個都在 billing-oracle，
        // 應該合併成一筆交易。zero-quota 自己執行沒問題，write-trail 失敗。
        fake.willReturnAffectedRows(1);
        fake.willThrow("ORA-00001: unique constraint violated");

        mockMvc.perform(post("/api/tasks/reset-user-quota/run")
                        .with(admin())
                        .with(SecurityMockMvcRequestPostProcessors.csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody(Map.of("userId", "123", "reason", "test"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FAILED"))
                .andExpect(jsonPath("$.steps[0].stepId").value("zero-quota"))
                .andExpect(jsonPath("$.steps[0].status").value("ROLLED_BACK"))
                .andExpect(jsonPath("$.steps[1].stepId").value("write-trail"))
                .andExpect(jsonPath("$.steps[1].status").value("FAILED"))
                .andExpect(jsonPath("$.steps[1].errorMessage").value("ORA-00001: unique constraint violated"));

        // 兩個 Step 共用同一個 session：只開一次、只 rollback 一次。
        assertThat(fake.opens).hasSize(1);
        assertThat(fake.executes).hasSize(2);
        assertThat(fake.rolledBackTargets).containsExactly("billing-oracle");
        assertThat(fake.committedTargets).isEmpty();
    }

    @Test
    void failureInLaterTransactionDoesNotUndoAnEarlierCommittedOneAndAbortsTheRest() throws Exception {
        // cross-target-fixture 切成三筆交易：[step-a1] / [step-b1] / [step-a2]。
        // 第一筆成功 commit，第二筆失敗，第三筆應該完全沒被送到資料庫。
        fake.willReturnAffectedRows(1); // step-a1
        fake.willThrow("connection reset"); // step-b1

        mockMvc.perform(post("/api/tasks/cross-target-fixture/run")
                        .with(admin())
                        .with(SecurityMockMvcRequestPostProcessors.csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody(Map.of("userId", "123"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PARTIAL"))
                .andExpect(jsonPath("$.steps[0].stepId").value("step-a1"))
                .andExpect(jsonPath("$.steps[0].status").value("COMMITTED"))
                .andExpect(jsonPath("$.steps[1].stepId").value("step-b1"))
                .andExpect(jsonPath("$.steps[1].status").value("FAILED"))
                .andExpect(jsonPath("$.steps[2].stepId").value("step-a2"))
                .andExpect(jsonPath("$.steps[2].status").value("NOT_RUN"));

        assertThat(fake.committedTargets).containsExactly("billing-oracle");
        assertThat(fake.rolledBackTargets).containsExactly("member-mysql");
        // step-a2 屬於第三筆交易，中止後根本沒開過 session、沒送過任何敘述。
        assertThat(fake.opens).hasSize(2);
        assertThat(fake.executes).hasSize(2);
    }

    @Test
    void allTransactionsCommittingIsOverallSuccess() throws Exception {
        fake.willReturnAffectedRows(1);
        fake.willReturnAffectedRows(1);
        fake.willReturnAffectedRows(1);

        mockMvc.perform(post("/api/tasks/cross-target-fixture/run")
                        .with(admin())
                        .with(SecurityMockMvcRequestPostProcessors.csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody(Map.of("userId", "123"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUCCESS"))
                .andExpect(jsonPath("$.steps[0].status").value("COMMITTED"))
                .andExpect(jsonPath("$.steps[1].status").value("COMMITTED"))
                .andExpect(jsonPath("$.steps[2].status").value("COMMITTED"));

        assertThat(fake.opens).hasSize(3);
        assertThat(fake.committedTargets).containsExactly("billing-oracle", "member-mysql", "billing-oracle");
    }

    @Test
    void firstStepFailingMeansNothingEverCommitsAndOverallStatusIsFailed() throws Exception {
        fake.willThrow("connection refused");

        mockMvc.perform(post("/api/tasks/cross-target-fixture/run")
                        .with(admin())
                        .with(SecurityMockMvcRequestPostProcessors.csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody(Map.of("userId", "123"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FAILED"))
                .andExpect(jsonPath("$.steps[0].status").value("FAILED"))
                .andExpect(jsonPath("$.steps[1].status").value("NOT_RUN"))
                .andExpect(jsonPath("$.steps[2].status").value("NOT_RUN"));

        assertThat(fake.committedTargets).isEmpty();
        assertThat(fake.executes).hasSize(1);
    }
}
