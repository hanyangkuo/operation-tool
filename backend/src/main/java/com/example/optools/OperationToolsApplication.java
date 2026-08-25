package com.example.optools;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class OperationToolsApplication {
    public static void main(String[] args) {
        SpringApplication.run(OperationToolsApplication.class, args);
    }
}
