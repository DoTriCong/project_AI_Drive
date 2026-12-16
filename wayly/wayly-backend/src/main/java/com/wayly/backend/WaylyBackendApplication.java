package com.wayly.backend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class WaylyBackendApplication {
    public static void main(String[] args) {
        SpringApplication.run(WaylyBackendApplication.class, args);
    }
}
