package tn.esprit.refood.intelligence.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.esprit.refood.intelligence.entity.AssociationRecommendation;
import tn.esprit.refood.intelligence.service.RecommendationService;

import java.util.List;

/**
 * Contrôleur REST pour les recommandations d'associations.
 * Appelé par MS4 (Dons) pour trouver des associations compatibles.
 */
@RestController
@RequestMapping("/recommendations")
@Tag(name = "Recommendations", description = "Recommandations d'associations")
public class RecommendationController {

    private final RecommendationService recommendationService;

    public RecommendationController(RecommendationService recommendationService) {
        this.recommendationService = recommendationService;
    }

    /**
     * GET /recommendations/associations?offerCategory=xxx
     * Récupérer les associations recommandées pour une catégorie d'offre.
     */
    @GetMapping("/associations")
    @Operation(summary = "Associations compatibles")
    public ResponseEntity<List<AssociationRecommendation>> getAssociations(
            @RequestParam String offerCategory) {

        List<AssociationRecommendation> recommendations =
                recommendationService.getRecommendationsByCategory(offerCategory);

        if (recommendations.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(recommendations);
    }

    /**
     * GET /recommendations/association/{associationId}
     * Récupérer les recommandations pour une association spécifique.
     */
    @GetMapping("/association/{associationId}")
    @Operation(summary = "Recommandations par association")
    public ResponseEntity<List<AssociationRecommendation>> getRecommendationsByAssociation(
            @PathVariable String associationId) {

        List<AssociationRecommendation> recommendations =
                recommendationService.getRecommendationsByAssociation(associationId);

        return ResponseEntity.ok(recommendations);
    }

    /**
     * GET /recommendations/all
     * Récupérer toutes les recommandations (admin/debug).
     */
    @GetMapping("/all")
    @Operation(summary = "Toutes les recommandations")
    public ResponseEntity<List<AssociationRecommendation>> getAllRecommendations() {
        List<AssociationRecommendation> recommendations = recommendationService.getAllRecommendations();
        return ResponseEntity.ok(recommendations);
    }
}
