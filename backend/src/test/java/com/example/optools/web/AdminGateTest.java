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
class AdminGateTest {

    @Autowired
    private WebApplicationContext context;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        // Spring Boot 4 拿掉了 @AutoConfigureMockMvc，改回手動組裝 MockMvc +
        // Spring Security 的測試支援，才能用 oidcLogin() 這個 RequestPostProcessor
        // ——RestTestClient 目前的 fluent API 沒有對應的 .with(...) 掛勾。
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    @Test
    void adminSeesOwnUsernameAndAdminFlag() throws Exception {
        mockMvc.perform(get("/api/me")
                        .with(oidcLogin()
                                .idToken(token -> token.claim("preferred_username", "alice"))
                                .authorities(new SimpleGrantedAuthority(AdminAwareOidcUserService.ADMIN_AUTHORITY))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.preferredUsername").value("alice"))
                .andExpect(jsonPath("$.admin").value(true));
    }

    @Test
    void nonAdminSeesOwnUsernameWithoutAdminFlag() throws Exception {
        mockMvc.perform(get("/api/me")
                        .with(oidcLogin()
                                .idToken(token -> token.claim("preferred_username", "eve"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.preferredUsername").value("eve"))
                .andExpect(jsonPath("$.admin").value(false));
    }

    @Test
    void unauthenticatedRequestIsRedirectedToLogin() throws Exception {
        mockMvc.perform(get("/api/me"))
                .andExpect(status().is3xxRedirection());
    }

    @Test
    void nonAdminIsForbiddenFromOtherApiEndpoints() throws Exception {
        mockMvc.perform(get("/api/anything")
                        .with(oidcLogin()
                                .idToken(token -> token.claim("preferred_username", "eve"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminReachesUnmappedApiPathAsNotFoundRatherThanForbidden() throws Exception {
        mockMvc.perform(get("/api/anything")
                        .with(oidcLogin()
                                .idToken(token -> token.claim("preferred_username", "alice"))
                                .authorities(new SimpleGrantedAuthority(AdminAwareOidcUserService.ADMIN_AUTHORITY))))
                .andExpect(status().isNotFound());
    }
}
