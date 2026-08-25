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
class TaskListControllerTest {

    @Autowired
    private WebApplicationContext context;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    @Test
    void adminSeesTheTaskCatalogWithoutSql() throws Exception {
        mockMvc.perform(get("/api/tasks")
                        .with(oidcLogin()
                                .idToken(token -> token.claim("preferred_username", "alice"))
                                .authorities(new SimpleGrantedAuthority(AdminAwareOidcUserService.ADMIN_AUTHORITY))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == 'reset-user-quota')].name").value("重設使用者額度"))
                .andExpect(jsonPath("$[?(@.id == 'reset-user-quota')].category").value("billing"))
                .andExpect(jsonPath("$[?(@.id == 'unlock-member-account')].category").value("member"));
    }

    @Test
    void nonAdminIsForbidden() throws Exception {
        mockMvc.perform(get("/api/tasks")
                        .with(oidcLogin()
                                .idToken(token -> token.claim("preferred_username", "eve"))))
                .andExpect(status().isForbidden());
    }
}
