package com.wayly.backend;

import com.wayly.backend.config.DotEnv;
import java.nio.file.Path;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class WaylyBackendApplication {
    public static void main(String[] args) {
        SpringApplication app = new SpringApplication(WaylyBackendApplication.class);
        app.setDefaultProperties(DotEnv.load(Path.of("")));
        app.run(args);
    }
}
