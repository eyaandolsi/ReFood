package tn.esprit.refood.intelligence.repository;

import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;
import tn.esprit.refood.intelligence.entity.AssociationRecommendation;

import java.util.List;

/**
 * Repository pour les recommandations d'associations.
 */
@Repository
public interface AssociationRecommendationRepository extends MongoRepository<AssociationRecommendation, String> {

    /**
     * Récupérer les recommandations pour une association
     */
    List<AssociationRecommendation> findByAssociationId(String associationId);

    /**
     * Récupérer les recommandations pour une catégorie d'offre
     */
    List<AssociationRecommendation> findByOfferCategory(String offerCategory);

    /**
     * Récupérer les recommandations pour une catégorie, triées par score décroissant
     */
    List<AssociationRecommendation> findByOfferCategoryOrderByScoreDesc(String offerCategory);

    /**
     * Récupérer les recommandations avec un score minimum
     */
    List<AssociationRecommendation> findByScoreGreaterThanEqual(Double minScore);
}
