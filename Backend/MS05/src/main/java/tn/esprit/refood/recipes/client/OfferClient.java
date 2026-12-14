package tn.esprit.refood.recipes.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * Client Feign pour MS01 (Offres).
 * Utilisé quand une recette est mise en vente : on crée une offre dans MS01.
 */
@FeignClient(name = "ms01-offers")
public interface OfferClient {

    /**
     * Crée une offre dans MS01 à partir d'une recette.
     */
    @PostMapping("/offres")
    OffreInfo createOffre(@RequestBody OffreRequest request);
}
