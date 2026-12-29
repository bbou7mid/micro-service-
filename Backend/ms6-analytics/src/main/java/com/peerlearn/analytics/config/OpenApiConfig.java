package com.peerlearn.analytics.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI analyticsOpenAPI() {
        return new OpenAPI()
                .components(new Components().addSecuritySchemes("bearerAuth", new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")
                        .description("JWT renvoye par POST /api/auth/login (MS1)")))
                .addSecurityItem(new SecurityRequirement().addList("bearerAuth"))
                .info(new Info()
                        .title("PeerLearn - MS6 Analytics")
                        .version("1.0.0")
                        .description("""
                                Microservice MS6 (Analytics) for the PeerLearn peer-tutoring platform (ESPRIT MT-41).
                                Provides student learning progress, course analytics, tutor rankings, teacher/admin dashboard, and weekly activity reports.
                                
                                Log in with MS1 (`POST /api/auth/login`), then paste the token in **Authorize**. The Gateway reads the role from the token.""")
                        .contact(new Contact()
                                .name("Oussema Matmati — PeerLearn MS6")
                        ));
    }
}
