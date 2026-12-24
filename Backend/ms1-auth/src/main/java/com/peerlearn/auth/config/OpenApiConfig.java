package com.peerlearn.auth.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI authOpenAPI() {
        return new OpenAPI()
                .components(new Components()
                        .addSecuritySchemes("bearerAuth", new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("JWT returned by POST /api/auth/login (or Keycloak realm 'peerlearn')")))
                .info(new Info()
                        .title("PeerLearn - MS1 Auth")
                        .version("1.0.0")
                        .description("""
                                Microservice MS1 (Auth) for the PeerLearn peer-tutoring platform (ESPRIT MT-41).
                                Manages user accounts, roles (STUDENT, TEACHER, ADMIN), activation status, JWT / Keycloak authentication, and publishes AccountRegistered events via RabbitMQ.

                                **Standalone testing:** Use `POST /api/auth/register` or `POST /api/dev/seed`, then `POST /api/auth/login` to obtain a JWT, or pass `X-User-Role` / `X-User-Id` headers.""")
                        .contact(new Contact()
                                .name("PeerLearn MS1 Auth")));
    }
}
