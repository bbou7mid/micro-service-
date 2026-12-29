package tn.esprit.peerlearn.ms3courseresource.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Ajoute le bouton Authorize : Swagger envoie alors le jeton a chaque demande. */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI courseOpenAPI() {
        return new OpenAPI()
                .components(new Components().addSecuritySchemes("bearerAuth", new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")
                        .description("JWT renvoye par POST /api/auth/login (MS1)")))
                .addSecurityItem(new SecurityRequirement().addList("bearerAuth"))
                .info(new Info()
                        .title("PeerLearn - MS3 Course & Resource")
                        .version("1.0.0")
                        .description("Modules, cours et ressources. Connectez-vous sur MS1, puis collez le jeton dans Authorize."));
    }
}
