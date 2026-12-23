package com.taimoor.urlshortener.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** OpenAPI metadata — powers the Swagger UI at /swagger-ui.html. */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI urlShortenerApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("URL Shortener + Analytics API")
                        .version("1.0.0")
                        .description("Create short links, redirect visitors, and read click "
                                + "analytics (per-day clicks, referrers, devices, countries). "
                                + "Day 3 of a 30-day professional Java/Spring Boot portfolio.")
                        .license(new License().name("MIT")
                                .url("https://opensource.org/licenses/MIT")));
    }
}
