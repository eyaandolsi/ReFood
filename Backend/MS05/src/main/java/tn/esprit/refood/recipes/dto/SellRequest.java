package tn.esprit.refood.recipes.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.Date;

/**
 * Requête pour mettre une recette en vente : crée une offre dans MS01.
 */
public record SellRequest(
        @NotBlank String typeOffre,        // OFFRE_PAYANTE ou OFFRE_GRATUITE
        @NotNull @Positive Integer quantite,
        Date dateExpiration,               // optionnel, doit être dans le futur
        Long categorieId                   // optionnel
) {
}
