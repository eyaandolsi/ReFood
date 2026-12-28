package tn.esprit.refood.intelligence.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tn.esprit.refood.intelligence.service.PredictionService;

/**
 * Contrôleur REST pour lancer les analyses.
 * Endpoint admin pour rafraîchir les prédictions.
 */
@RestController
@RequestMapping("/analysis")
@Tag(name = "Analysis", description = "Gestion des analyses")
public class AnalysisController {

    private final PredictionService predictionService;

    public AnalysisController(PredictionService predictionService) {
        this.predictionService = predictionService;
    }

    /**
     * POST /analysis/refresh
     * Relancer l'analyse complète et générer de nouvelles prédictions.
     * Endpoint réservé à l'admin (rôle ADMIN du jeton Keycloak).
     */
    @PostMapping("/refresh")
    @Operation(summary = "Relancer l'analyse")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> refreshAnalysis() {
        predictionService.refreshAnalysis();
        return ResponseEntity.status(HttpStatus.ACCEPTED).build();
    }
}
