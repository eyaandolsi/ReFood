package tn.esprit.refood.intelligence.repository;

import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;
import tn.esprit.refood.intelligence.entity.SurplusPrediction;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Repository pour les prédictions de surplus.
 */
@Repository
public interface SurplusPredictionRepository extends MongoRepository<SurplusPrediction, String> {

    /**
     * Récupérer les prédictions pour un commerçant
     */
    List<SurplusPrediction> findByMerchantId(String merchantId);

    /**
     * Récupérer les prédictions pour une catégorie
     */
    List<SurplusPrediction> findByCategory(String category);

    /**
     * Récupérer les prédictions pour une date donnée
     */
    List<SurplusPrediction> findByForDate(LocalDate forDate);

    /**
     * Récupérer la prédiction la plus récente pour un commerçant et une catégorie
     */
    Optional<SurplusPrediction> findFirstByMerchantIdAndCategoryOrderByGeneratedAtDesc(String merchantId, String category);

    /**
     * Récupérer les prédictions fiables (confidence >= 0.7)
     */
    List<SurplusPrediction> findByConfidenceGreaterThanEqual(Double minConfidence);
}
