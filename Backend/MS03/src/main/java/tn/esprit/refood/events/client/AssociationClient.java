package tn.esprit.refood.events.client;

import java.util.List;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/** Appel synchrone vers MS04 (Dons et associations), résolu par son nom dans Eureka. */
@FeignClient(name = "ms04-donations")
public interface AssociationClient {

    @GetMapping("/associations/{id}")
    AssociationInfo getAssociation(@PathVariable("id") Long id);

    /** Liste publique des associations vérifiées. */
    @GetMapping("/associations/annuaire")
    List<AssociationInfo> getAnnuaire();
}
