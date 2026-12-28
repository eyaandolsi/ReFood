package tn.esprit.refood.donations.config;

import io.swagger.v3.oas.models.*;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.security.*;
import io.swagger.v3.oas.models.servers.Server;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.*;
import java.util.Map;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI donationsOpenAPI() {
        return new OpenAPI()
                .info(new Info().title("ReFood - MS04 Dons et associations").version("1.0"))
                .addServersItem(new Server().url("http://localhost:9000/api"))
                .components(new Components().addSecuritySchemes("bearer",
                        new SecurityScheme().type(SecurityScheme.Type.HTTP)
                                .scheme("bearer").bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList("bearer"));
    }

    @Bean
    public OpenApiCustomizer codesErreur() {
        return api -> api.getPaths().values().forEach(path -> path.readOperations().forEach(op ->
                Map.of("400", "Données invalides", "401", "Jeton absent ou expiré",
                                "403", "Rôle insuffisant", "404", "Introuvable", "409", "Conflit")
                        .forEach((code, texte) -> op.getResponses()
                                .addApiResponse(code, new ApiResponse().description(texte)))));
    }
}