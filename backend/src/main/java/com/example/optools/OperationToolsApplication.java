package com.example.optools;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

// Target 的 DataSource 全部由 TargetRegistry 手動建立，
// 因此關閉 Spring Boot 預設的單一 DataSource 自動組態。
@SpringBootApplication(exclude = DataSourceAutoConfiguration.class)
@ConfigurationPropertiesScan
public class OperationToolsApplication {
    public static void main(String[] args) {
        SpringApplication.run(OperationToolsApplication.class, args);
    }
}
