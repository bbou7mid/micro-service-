package com.esprit.peerlearn.assessment.config;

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
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
            .info(new Info().title("PeerLearn - Assessment Service (MS5)").version("1.1.0")
                .description("Quiz et correction automatique. 1) Connectez-vous sur MS1 et collez le jeton dans Authorize. "
                    + "2) TEACHER : creez un quiz. 3) STUDENT : ouvrez-le (le chronometre demarre), puis envoyez vos reponses. "
                    + "Reussite a partir de 50 %."))
            .components(new Components().addSecuritySchemes("bearerAuth",
                new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")))
            .addSecurityItem(new SecurityRequirement().addList("bearerAuth"));
    }
}
