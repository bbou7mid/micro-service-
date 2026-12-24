package com.peerlearn.forum.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI forumOpenApi() {
        return new OpenAPI()
            .info(new Info().title("PeerLearn - Forum-Chat Service (MS7)").version("1.0.0")
                .description("Questions, reponses, votes, moderation et chat par cours. "
                    + "Connectez-vous sur MS1 et collez le jeton dans Authorize. "
                    + "Chat en direct : WebSocket STOMP sur /ws, envoi vers /app/chat/{courseId}, "
                    + "reception sur /topic/chat/{courseId}."))
            .components(new Components().addSecuritySchemes("bearerAuth",
                new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")))
            .addSecurityItem(new SecurityRequirement().addList("bearerAuth"));
    }
}
