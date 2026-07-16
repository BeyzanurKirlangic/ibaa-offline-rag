package com.ibaa.backend.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI ibaaOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("İBAA Offline RAG API")
                        .description("İBAA Masaüstü Offline RAG Sistemi")
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("İBAA")
                                .email("developer@ibaa.local")));
    }
}