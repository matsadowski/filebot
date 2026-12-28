package org.ing.filebot.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI filebotOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("FileBot REST API")
                        .version("2.0.0-SNAPSHOT")
                        .description("Rule-based file automation API refactored to Spring Boot with Prometheus & Grafana monitoring."));
    }
}
