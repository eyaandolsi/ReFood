package tn.esprit.refood.events.dto;

import tn.esprit.refood.events.domain.Inscription;
import tn.esprit.refood.events.domain.StatutInscription;

import java.time.LocalDateTime;

public record InscriptionResponse(Long id, String participantId, LocalDateTime dateInscription,
                                  StatutInscription statut) {

    public static InscriptionResponse from(Inscription i) {
        return new InscriptionResponse(i.getId(), i.getParticipantId(), i.getDateInscription(), i.getStatut());
    }
}
