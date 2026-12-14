package tn.esprit.refood.intelligence.service;

import tn.esprit.refood.intelligence.dto.RecipeOfferDTO;

import java.util.List;

/**
 * Service de recommandation des offres de recettes.
 * Croise les événements recipe.sold (MS05) et offer.published (MS01)
 * stockés dans MongoDB pour recommander les recettes mises en vente.
 */
public interface RecipeOfferService {

    /**
     * Retourne les offres de recettes recommandées, triées par score décroissant.
     * @param typeOffre filtre optionnel : OFFRE_PAYANTE ou OFFRE_GRATUITE (null = tous)
     * @param limit nombre max de résultats (0 = tous)
     */
    List<RecipeOfferDTO> getRecipeOffers(String typeOffre, int limit);
}
