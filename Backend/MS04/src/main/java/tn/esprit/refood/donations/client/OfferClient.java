package tn.esprit.refood.donations.client;

import java.util.List;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * Client Feign pour communiquer de manière synchrone avec MS01 (Offres).
 * La résolution du service se fait via Eureka (load balancing automatique).
 */
@FeignClient(name = "ms01-offers")
public interface OfferClient {

    /**
     * Lister les offres (route publique).
     */
    @GetMapping("/offres")
    List<OffreInfo> getOffres();

    /**
     * Consulter une offre par son identifiant.
     */
    @GetMapping("/offres/{id}")
    OffreInfo getOffre(@PathVariable Long id);

    /**
     * Réserver une quantité sur une offre.
     */
    @PostMapping("/offres/{id}/reserve")
    OffreInfo reserve(@PathVariable Long id, @RequestParam Integer quantite);

    /**
     * Libérer une quantité précédemment réservée.
     */
    @PostMapping("/offres/{id}/release")
    OffreInfo release(@PathVariable Long id, @RequestParam Integer quantite);
}
