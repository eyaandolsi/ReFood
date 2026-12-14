package tn.esprit.refood.intelligence.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;

/**
 * Client Feign pour communiquer de manière synchrone avec MS04 (Dons et associations).
 * La résolution du service se fait via Eureka (load balancing automatique).
 */
@FeignClient(name = "ms04-donations")
public interface AssociationClient {

    /**
     * Récupérer toutes les associations enregistrées dans MS04.
     */
    @GetMapping("/associations")
    List<AssociationInfo> getAssociations();
}
