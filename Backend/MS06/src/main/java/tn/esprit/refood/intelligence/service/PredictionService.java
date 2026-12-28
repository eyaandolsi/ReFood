package tn.esprit.refood.intelligence.service;

import tn.esprit.refood.intelligence.dto.SemaineDTO;
import tn.esprit.refood.intelligence.entity.SurplusPrediction;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Service pour la génération des prédictions de surplus.
 */
public interface PredictionService {

    /**
     * Générer une prédiction pour un commerçant et une catégorie.
     * Algorithme simplifié pour MVP.
     */
    SurplusPrediction generatePrediction(String merchantId, String category, LocalDate forDate);

    /**
     * Récupérer la prédiction la plus récente pour un commerçant et une catégorie.
     */
    Optional<SurplusPrediction> getLatestPrediction(String merchantId, String category);

    /**
     * Récupérer toutes les prédictions pour un commerçant.
     */
    List<SurplusPrediction> getPredictionsByMerchant(String merchantId);

    /**
     * Récupérer les prédictions fiables (confidence >= 0.7).
     */
    List<SurplusPrediction> getReliablePredictions();

    /**
     * Quantités proposées par un commerçant sur les dernières semaines, par catégorie.
     */
    List<SemaineDTO> getHistorique(String merchantId);

    /**
     * Prédictions dont le surplus prévu est élevé, la plus importante en premier.
     */
    List<SurplusPrediction> getAlertes(String merchantId);

    /**
     * Lancer une analyse complète et générer de nouvelles prédictions.
     */
    void refreshAnalysis();
}
