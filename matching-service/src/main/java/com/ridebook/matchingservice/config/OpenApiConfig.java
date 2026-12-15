package com.ridebook.matchingservice.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI matchingServiceOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("RideFlow - Matching Service API")
                        .description("APIs for ride matching and driver reservation.")
                        .version("v1.0"));
    }
}