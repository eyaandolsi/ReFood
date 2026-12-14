package tn.esprit.refood.intelligence.service;

import tn.esprit.refood.intelligence.entity.AssociationRecommendation;

import java.util.List;

/**
 * Service pour la génération des recommandations d'associations.
 */
public interface RecommendationService {

    /**
     * Générer des recommandations pour une catégorie d'offre.
     */
    List<AssociationRecommendation> generateRecommendations(String offerCategory);

    /**
     * Récupérer les recommandations pour une catégorie, triées par score.
     */
    List<AssociationRecommendation> getRecommendationsByCategory(String offerCategory);

    /**
     * Récupérer les recommandations pour une association.
     */
    List<AssociationRecommendation> getRecommendationsByAssociation(String associationId);

    /**
     * Récupérer toutes les recommandations.
     */
    List<AssociationRecommendation> getAllRecommendations();
}
