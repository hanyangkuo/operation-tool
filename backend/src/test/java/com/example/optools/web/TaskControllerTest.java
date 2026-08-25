package com.example.optools.web;

import com.example.optools.security.AdminAwareOidcUserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.oidcLogin;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
class TaskControllerTest {

    @Autowired
    private WebApplicationContext context;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    private static org.springframework.test.web.servlet.request.RequestPostProcessor admin() {
        return oidcLogin()
                .idToken(token -> token.claim("preferred_username", "alice"))
                .authorities(new SimpleGrantedAuthority(AdminAwareOidcUserService.ADMIN_AUTHORITY));
    }

    @Test
    void adminSeesTheTaskCatalogWithoutSql() throws Exception {
        mockMvc.perform(get("/api/tasks").with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == 'reset-user-quota')].name").value("重設使用者額度"))
                .andExpect(jsonPath("$[?(@.id == 'reset-user-quota')].category").value("billing"))
                .andExpect(jsonPath("$[?(@.id == 'unlock-member-account')].category").value("member"));
    }

    @Test
    void nonAdminIsForbiddenFromTheList() throws Exception {
        mockMvc.perform(get("/api/tasks")
                        .with(oidcLogin().idToken(token -> token.claim("preferred_username", "eve"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void taskDetailIncludesParametersAndFullSql() throws Exception {
        mockMvc.perform(get("/api/tasks/reset-user-quota").with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.parameters[?(@.name == 'userId')].required").value(true))
                .andExpect(jsonPath("$.parameters[?(@.name == 'userId')].pattern").value("^\\d{1,10}$"))
                .andExpect(jsonPath("$.steps[0].target").value("billing-oracle"))
                .andExpect(jsonPath("$.steps[0].sql", org.hamcrest.Matchers.containsString("UPDATE user_quota")));
    }

    @Test
    void unknownTaskIsNotFound() throws Exception {
        mockMvc.perform(get("/api/tasks/does-not-exist").with(admin()))
                .andExpect(status().isNotFound());
    }

    @Test
    void nonAdminIsForbiddenFromDetail() throws Exception {
        mockMvc.perform(get("/api/tasks/reset-user-quota")
                        .with(oidcLogin().idToken(token -> token.claim("preferred_username", "eve"))))
                .andExpect(status().isForbidden());
    }
}
