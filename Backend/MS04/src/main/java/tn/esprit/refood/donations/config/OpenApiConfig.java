package tn.esprit.refood.donations.config;

import io.swagger.v3.core.util.Json;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;
import java.util.Map;

/**
 * Documentation OpenAPI, consultée via la Gateway : http://localhost:9000/swagger-ui.html
 * Les requêtes « Try it out » passent par la Gateway avec le jeton saisi dans « Authorize ».
 */
@Configuration
public class OpenApiConfig {

    /** Chemins consultables (GET) sans jeton : mêmes règles que SecurityConfig. */
    private static final List<String> LECTURE_PUBLIQUE = List.of();

    /** Exemples de corps de requête, par chemin. */
    private static final Map<String, String> EXEMPLES = Map.ofEntries(
            Map.entry("/associations", """
                    {"nom": "Association Solidarité", "telephone": "20123456"}"""),
            Map.entry("/needs", """
                    {"associationId": 1, "categorie": "Boulangerie", "quantite": 10, "urgence": "MOYENNE", "dateLimite": "2027-01-31"}"""),
            Map.entry("/donations", """
                    {"offreId": 1, "associationId": 1, "quantite": 2}"""),
            Map.entry("/donations/{id}/refuse", """
                    {"motif": "Quantité insuffisante"}"""),
            Map.entry("/donations/{id}/slot", """
                    {"dateDebut": "2027-01-10T10:00:00", "dateFin": "2027-01-10T12:00:00"}"""));

    @Bean
    public OpenAPI refoodOpenAPI(@Value("${gateway.url:http://localhost:9000/api}") String gatewayUrl) {
        return new OpenAPI()
                .info(new Info().title("ReFood - MS04 Dons et associations").description("Associations, besoins et demandes de dons").version("2.0"))
                .addServersItem(new Server().url(gatewayUrl).description("API Gateway"))
                .components(new Components().addSecuritySchemes("bearer", new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")
                        .description("Jeton délivré par Keycloak (realm refood)")))
                .addSecurityItem(new SecurityRequirement().addList("bearer"));
    }

    /** Ajoute à chaque opération les codes de retour communs et les exemples. */
    @Bean
    public OpenApiCustomizer reponsesCommunes() {
        return api -> api.getPaths().forEach((chemin, item) ->
                item.readOperationsMap().forEach((methode, op) -> documenter(chemin, methode, op)));
    }

    private void documenter(String chemin, PathItem.HttpMethod methode, Operation op) {
        if (op.getResponses() == null) {
            op.setResponses(new ApiResponses());
        }
        boolean publique = methode == PathItem.HttpMethod.GET && !chemin.endsWith("/recommandations")
                && LECTURE_PUBLIQUE.stream().anyMatch(chemin::startsWith);
        if (publique) {
            op.setSecurity(List.of());
        } else {
            ajouter(op, "401", "Jeton absent, invalide ou expiré");
            ajouter(op, "403", "Rôle insuffisant");
        }
        if (chemin.contains("{")) {
            ajouter(op, "404", "Ressource introuvable");
        }
        if (op.getRequestBody() != null) {
            ajouter(op, "400", "Requête invalide");
            ajouter(op, "409", "Règle métier non respectée");
            if (EXEMPLES.containsKey(chemin) && op.getRequestBody().getContent() != null) {
                op.getRequestBody().getContent().values()
                        .forEach(contenu -> contenu.setExample(lire(EXEMPLES.get(chemin))));
            }
        }
    }

    private void ajouter(Operation op, String code, String description) {
        if (!op.getResponses().containsKey(code)) {
            op.getResponses().addApiResponse(code, new ApiResponse().description(description));
        }
    }

    private Object lire(String json) {
        try {
            return Json.mapper().readTree(json);
        } catch (Exception e) {
            throw new IllegalStateException("Exemple OpenAPI invalide", e);
        }
    }
}
