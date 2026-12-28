package tn.esprit.refood.recipes.config;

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
    private static final List<String> LECTURE_PUBLIQUE = List.of("/recettes", "/ingredients");

    /** Exemples de corps de requête, par chemin. */
    private static final Map<String, String> EXEMPLES = Map.ofEntries(
            Map.entry("/recettes", """
                    {"titre": "Soupe de légumes", "instructions": "Couper, cuire, mixer.", "tempsPreparation": 30, "difficulte": "FACILE", "ingredients": [{"ingredient": {"id": 1}, "quantite": 2, "unite": "pièce"}]}"""),
            Map.entry("/ingredients", """
                    {"nom": "Tomate", "categorie": "Légume"}"""),
            Map.entry("/recettes/{id}/sell", """
                    {"typeOffre": "OFFRE_GRATUITE", "quantite": 2}"""),
            Map.entry("/garde-manger", """
                    {"utilisateurId": "citoyen1", "nom": "Lait", "datePeremption": "2027-01-05"}"""));

    @Bean
    public OpenAPI refoodOpenAPI(@Value("${gateway.url:http://localhost:9000/api}") String gatewayUrl) {
        return new OpenAPI()
                .info(new Info().title("ReFood - MS05 Recettes anti-gaspillage").description("Recettes, ingrédients, favoris et garde-manger").version("2.0"))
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
