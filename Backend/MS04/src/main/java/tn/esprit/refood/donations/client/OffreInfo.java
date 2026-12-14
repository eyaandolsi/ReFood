package tn.esprit.refood.donations.client;

/**
 * DTO minimal représentant une offre MS01 pour les appels Feign.
 */
public record OffreInfo(
        Long id,
        String titre,
        Integer quantite,
        String typeOffre,
        String statutOffre
) {
}
