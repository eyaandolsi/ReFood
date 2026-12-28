package tn.esprit.refood.intelligence.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import tn.esprit.refood.intelligence.dto.SemaineDTO;
import tn.esprit.refood.intelligence.entity.SurplusPrediction;
import tn.esprit.refood.intelligence.service.PredictionService;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Contrôleur REST pour les prédictions de surplus.
 * Appelé par MS1 (Offres) pour anticiper les surplus.
 */
@RestController
@RequestMapping("/predictions")
@Tag(name = "Predictions", description = "Prédictions de surplus")
public class PredictionController {

    private final PredictionService predictionService;

    public PredictionController(PredictionService predictionService) {
        this.predictionService = predictionService;
    }

    /**
     * GET /predictions/surplus?merchantId=xxx&category=yyy&forDate=zzz
     * Récupérer ou générer une prédiction de surplus.
     */
    @GetMapping("/surplus")
    @Operation(summary = "Prédire les surplus")
    @PreAuthorize("hasAnyRole('COMMERCANT','ADMIN')")
    public ResponseEntity<SurplusPrediction> getSurplusPrediction(
            @RequestParam String merchantId,
            @RequestParam String category,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate forDate) {

        LocalDate targetDate = (forDate != null) ? forDate : LocalDate.now().plusDays(1);

        // Vérifier si une prédiction existe déjà
        Optional<SurplusPrediction> existing = predictionService.getLatestPrediction(merchantId, category);

        if (existing.isPresent() && targetDate.equals(existing.get().getForDate())
                && existing.get().getExplication() != null) {
            return ResponseEntity.ok(existing.get());
        }

        // Sinon en générer une nouvelle
        SurplusPrediction prediction = predictionService.generatePrediction(merchantId, category, targetDate);
        return ResponseEntity.ok(prediction);
    }

    /**
     * GET /predictions/surplus/merchant/{merchantId}
     * Récupérer toutes les prédictions pour un commerçant.
     */
    @GetMapping("/surplus/merchant/{merchantId}")
    @Operation(summary = "Prédictions par commerçant")
    @PreAuthorize("hasAnyRole('COMMERCANT','ADMIN')")
    public ResponseEntity<List<SurplusPrediction>> getPredictionsByMerchant(
            @PathVariable String merchantId) {

        List<SurplusPrediction> predictions = predictionService.getPredictionsByMerchant(merchantId);
        return ResponseEntity.ok(predictions);
    }

    /**
     * GET /predictions/surplus/alertes?merchantId=xxx
     * Catégories pour lesquelles un surplus élevé est prévu.
     */
    @GetMapping("/surplus/alertes")
    @Operation(summary = "Alertes de surplus élevé")
    @PreAuthorize("hasAnyRole('COMMERCANT','ADMIN')")
    public List<SurplusPrediction> getAlertes(@RequestParam String merchantId) {
        return predictionService.getAlertes(merchantId);
    }

    /**
     * GET /predictions/historique?merchantId=xxx
     * Quantités proposées chaque semaine : sert au graphique du tableau de bord.
     */
    @GetMapping("/historique")
    @Operation(summary = "Historique hebdomadaire d'un commerçant")
    @PreAuthorize("hasAnyRole('COMMERCANT','ADMIN')")
    public List<SemaineDTO> getHistorique(@RequestParam String merchantId) {
        return predictionService.getHistorique(merchantId);
    }

    /**
     * GET /predictions/surplus/reliable
     * Récupérer les prédictions fiables (confidence >= 0.7).
     */
    @GetMapping("/surplus/reliable")
    @Operation(summary = "Prédictions fiables")
    @PreAuthorize("hasAnyRole('COMMERCANT','ADMIN')")
    public ResponseEntity<List<SurplusPrediction>> getReliablePredictions() {
        List<SurplusPrediction> predictions = predictionService.getReliablePredictions();
        return ResponseEntity.ok(predictions);
    }
}
