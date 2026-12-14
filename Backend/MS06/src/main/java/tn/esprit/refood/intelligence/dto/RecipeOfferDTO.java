package tn.esprit.refood.intelligence.dto;

/**
 * Offre issue d'une recette mise en vente (jointure recipe.sold + offer.published).
 * Recommandation calculée par MS06 à partir de l'historique MongoDB.
 */
public record RecipeOfferDTO(
        Long recetteId,
        Long offreId,
        String titre,
        String typeOffre,
        Integer quantite,
        String categorie,
        String statutOffre,
        double score,
        String dateVente
) {
}
