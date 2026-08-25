package com.example.optools;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.support.PropertySourcesPlaceholderConfigurer;

import static org.assertj.core.api.Assertions.assertThat;

class FailFastConfigurationTest {

    @Configuration
    static class RequiresExternalProperty {
        // 一般執行時，Spring Boot 的 @SpringBootApplication 會自動註冊這個 bean 來解析 ${...}
        // 佔位符；ApplicationContextRunner 只給一個空白的 context，所以要自己補上，
        // 否則未解析的佔位符會被當成純文字塞進去，測試就驗證不到 fail-fast。
        @Bean
        static PropertySourcesPlaceholderConfigurer placeholderConfigurer() {
            return new PropertySourcesPlaceholderConfigurer();
        }

        @Bean
        String requiredValue(@Value("${example.required}") String value) {
            return value;
        }
    }

    @Test
    void missingRequiredPropertyFailsStartupInsteadOfLater() {
        new ApplicationContextRunner()
                .withUserConfiguration(RequiresExternalProperty.class)
                .run(context -> assertThat(context).hasFailed());
    }
}
