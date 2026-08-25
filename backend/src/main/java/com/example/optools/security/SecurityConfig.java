package com.example.optools.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, AdminAwareOidcUserService oidcUserService) throws Exception {
        http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/actuator/health").permitAll()
                        .requestMatchers("/api/me").authenticated()
                        .requestMatchers("/api/**").hasAuthority(AdminAwareOidcUserService.ADMIN_AUTHORITY)
                        .anyRequest().authenticated())
                .oauth2Login(oauth2 -> oauth2
                        .userInfoEndpoint(userInfo -> userInfo.oidcUserService(oidcUserService)))
                // 執行 Task 是第一個會寫資料的 POST endpoint。CSRF 保護留著（不是
                // token-based API，是 cookie session），token 走 JS 讀得到的 cookie，
                // 前端讀出來放進 X-XSRF-TOKEN header 帶回來，這是 Spring Security
                // 官方給 SPA 場景的標準做法。
                .csrf(csrf -> csrf.csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse()));
        return http.build();
    }
}
