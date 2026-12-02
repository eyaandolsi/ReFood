package tn.esprit.refood.intelligence.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import tn.esprit.refood.intelligence.client.AssociationClient;
import tn.esprit.refood.intelligence.client.AssociationInfo;
import tn.esprit.refood.intelligence.dto.MLRecommendationRequest;
import tn.esprit.refood.intelligence.dto.MLRecommendationResponse;
import tn.esprit.refood.intelligence.entity.AssociationRecommendation;
import tn.esprit.refood.intelligence.repository.AssociationRecommendationRepository;
import tn.esprit.refood.intelligence.service.RecommendationService;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Implémentation du service de recommandation.
 * Appelle le service Python ML pour générer les recommandations (optionnel).
 */
@Service
public class RecommendationServiceImpl implements RecommendationService {

    private final AssociationRecommendationRepository repository;
    private final WebClient webClient;
    private final AssociationClient associationClient;
    private final Random random = new Random();

    public RecommendationServiceImpl(AssociationRecommendationRepository repository,
                                     WebClient webClient,
                                     AssociationClient associationClient) {
        this.repository = repository;
        this.webClient = webClient;
        this.associationClient = associationClient;
    }

    @Override
    public List<AssociationRecommendation> generateRecommendations(String offerCategory) {
        // Essayer d'appeler le service Python ML
        try {
            MLRecommendationRequest request = new MLRecommendationRequest(offerCategory, null);
            List<MLRecommendationResponse> mlResponses = webClient.post()
                    .uri("/recommend/associations")
                    .bodyValue(request)
                    .retrieve()
                    .bodyToFlux(MLRecommendationResponse.class)
                    .collectList()
                    .block();

            List<AssociationRecommendation> recommendations = new ArrayList<>();

            // Communication synchrone : récupérer les vraies associations vérifiées auprès de MS04
            // pour associer les scores ML à des IDs réels au lieu des IDs fictifs du modèle.
            List<AssociationInfo> associationsReelles = getVerifiedAssociations();

            int index = 0;
            for (MLRecommendationResponse mlResponse : mlResponses) {
                String associationId = (index < associationsReelles.size())
                        ? String.valueOf(associationsReelles.get(index).id())
                        : mlResponse.getAssociation_id();
                AssociationRecommendation rec = new AssociationRecommendation(
                        associationId,
                        mlResponse.getOffer_category(),
                        mlResponse.getScore()
                );
                recommendations.add(repository.save(rec));
                index++;
            }
            return recommendations;

        } catch (WebClientResponseException e) {
            // Fallback : utiliser l'algorithme simplifié si le service Python n'est pas dispo
            return generateFallbackRecommendations(offerCategory);
        } catch (Exception e) {
            // Fallback
            return generateFallbackRecommendations(offerCategory);
        }
    }

    /**
     * Récupère les associations vérifiées depuis MS04 via Feign.
     * Retourne une liste vide si MS04 est injoignable.
     */
    private List<AssociationInfo> getVerifiedAssociations() {
        try {
            List<AssociationInfo> associations = associationClient.getAssociations();
            if (associations == null) {
                return List.of();
            }
            return associations.stream().filter(AssociationInfo::verifiee).toList();
        } catch (Exception e) {
            return List.of();
        }
    }

    private List<AssociationRecommendation> generateFallbackRecommendations(String offerCategory) {
        List<AssociationRecommendation> recommendations = new ArrayList<>();
        List<AssociationInfo> associationsReelles = getVerifiedAssociations();
        String[] mockAssociations = {"assoc-001", "assoc-002", "assoc-003", "assoc-004", "assoc-005"};

        for (int i = 0; i < 3; i++) {
            String assocId = (!associationsReelles.isEmpty())
                    ? String.valueOf(associationsReelles.get(i % associationsReelles.size()).id())
                    : mockAssociations[random.nextInt(mockAssociations.length)];
            double score = 0.6 + (random.nextDouble() * 0.35);
            AssociationRecommendation rec = new AssociationRecommendation(assocId, offerCategory, score);
            recommendations.add(repository.save(rec));
        }
        return recommendations;
    }

    @Override
    public List<AssociationRecommendation> getRecommendationsByCategory(String offerCategory) {
        List<AssociationRecommendation> existing = repository.findByOfferCategoryOrderByScoreDesc(offerCategory);

        if (existing.isEmpty()) {
            return generateRecommendations(offerCategory);
        }

        return existing;
    }

    @Override
    public List<AssociationRecommendation> getRecommendationsByAssociation(String associationId) {
        return repository.findByAssociationId(associationId);
    }

    @Override
    public List<AssociationRecommendation> getAllRecommendations() {
        return repository.findAll();
    }
}
