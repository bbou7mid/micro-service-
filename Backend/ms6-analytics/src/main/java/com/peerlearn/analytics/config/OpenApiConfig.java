package com.peerlearn.analytics.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI analyticsOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("PeerLearn - MS6 Analytics")
                        .version("1.0.0")
                        .description("""
                                Microservice MS6 (Analytics) for the PeerLearn peer-tutoring platform (ESPRIT MT-41).
                                Provides student learning progress, course analytics, tutor rankings, teacher/admin dashboard, and weekly activity reports.
                                
                                **Standalone testing:** Use the `Dev tools` endpoints (`/api/dev/seed`, `/api/dev/events/*`) to populate data and simulate RabbitMQ events.
                                **Auth (header mode):** Pass `X-User-Role` (`STUDENT`, `TEACHER`, `ADMIN`) and optionally `X-User-Id` on protected endpoints.""")
                        .contact(new Contact()
                                .name("Oussema Matmati — PeerLearn MS6")
                        ));
    }
}
