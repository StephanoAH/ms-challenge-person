package com.pragma.person.application.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI personOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("— Person Microservice API")
                        .description("Reactive microservice for managing persons and bootcamp enrollments (HU 7).")
                        .version("1.0.0"));
    }
}
