package tn.esprit.refood.donations.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.refood.donations.dto.ImpactResponse;
import tn.esprit.refood.donations.entity.*;
import tn.esprit.refood.donations.repository.DonRepository;

import java.util.List;

/** Bilan d'impact d'une association, calculé à partir de ses dons reçus. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ImpactService {

    /**
     * kg de CO2 équivalent par kg d'aliment jeté.
     * Source : FAO, Food Wastage Footprint (2013) : 3,3 milliards de tonnes de CO2 équivalent
     * pour 1,3 milliard de tonnes d'aliments comestibles gaspillés, soit environ 2,5.
     */
    static final double CO2_PAR_KG = 2.5;

    private final DonRepository dons;
    private final AssociationService associations;

    public ImpactResponse calculer(Long associationId) {
        Association association = associations.getEntity(associationId);
        List<Don> tous = dons.findByAssociationId(associationId);
        List<Don> recus = tous.stream().filter(d -> d.getStatut() == StatutDon.RECU).toList();
        long enCours = tous.stream()
                .filter(d -> List.of(StatutDon.DEMANDE, StatutDon.ACCEPTE, StatutDon.PLANIFIE).contains(d.getStatut())).count();
        long quantite = recus.stream().mapToLong(Don::getQuantite).sum();
        return new ImpactResponse(associationId, association.getNom(), recus.size(), enCours, quantite,
                quantite * CO2_PAR_KG,
                "Estimation : 1 unité comptée comme 1 kg, 2,5 kg de CO2 équivalent par kg (FAO, 2013)");
    }
}
