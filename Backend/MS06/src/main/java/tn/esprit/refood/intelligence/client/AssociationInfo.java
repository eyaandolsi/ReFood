package tn.esprit.refood.intelligence.client;

/**
 * DTO minimal représentant une association MS04 pour les appels Feign.
 */
public record AssociationInfo(
        Long id,
        String nom,
        String adresse,
        String telephone,
        boolean verifiee
) {
}
