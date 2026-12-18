package com.pragma.person.infrastructure.adapters.external.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
public class ExternalWebClientsConfig {

    @Bean
    public WebClient bootcampWebClient(
            WebClient.Builder builder,
            @Value("${services.bootcamp.base-url:http://localhost:8083}") String baseUrl
    ) {
        return builder.baseUrl(baseUrl).build();
    }

    @Bean
    public WebClient reportWebClient(
            WebClient.Builder builder,
            @Value("${services.report.base-url:http://localhost:8085}") String baseUrl
    ) {
        return builder.baseUrl(baseUrl).build();
    }
}
