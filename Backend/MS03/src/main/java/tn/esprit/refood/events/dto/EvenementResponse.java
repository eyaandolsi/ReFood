package tn.esprit.refood.events.dto;

import tn.esprit.refood.events.domain.Evenement;
import tn.esprit.refood.events.domain.StatutEvenement;
import tn.esprit.refood.events.domain.TypeEvenement;

import java.time.LocalDateTime;
import java.util.List;

public record EvenementResponse(
        Long id, String titre, TypeEvenement type, Long associationId, String description, String lieu,
        LocalDateTime dateDebut, LocalDateTime dateFin, int capacite, StatutEvenement statut,
        String organisateurId, List<InscriptionResponse> inscriptions,
        String urlImage, int placesRestantes, int enAttente
) {
    public static EvenementResponse from(Evenement e) {
        return new EvenementResponse(e.getId(), e.getTitre(), e.getType(), e.getAssociationId(),
                e.getDescription(), e.getLieu(), e.getDateDebut(), e.getDateFin(), e.getCapacite(),
                e.getStatut(), e.getOrganisateurId(),
                e.getInscriptions().stream().map(InscriptionResponse::from).toList(),
                e.getUrlImage(), e.placesRestantes(), e.listeAttente().size());
    }
}
