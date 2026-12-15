package com.ridebook.rideservice.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI rideServiceOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("RideFlow - Ride Service API")
                        .description("APIs for ride creation, driver assignment, acceptance and ride lifecycle management.")
                        .version("v1.0"));
    }
}