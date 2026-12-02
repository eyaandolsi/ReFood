package tn.esprit.refood.donations.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import tn.esprit.refood.donations.entity.Don;
import tn.esprit.refood.donations.entity.StatutDon;

import java.util.HashMap;
import java.util.Map;

/**
 * Publisher d'événements RabbitMQ vers MS06 (Food Intelligence).
 */
@Service
public class DonEventPublisher {

    private static final Logger logger = LoggerFactory.getLogger(DonEventPublisher.class);
    private static final String ROUTING_KEY = "donation.received";

    private final RabbitTemplate rabbitTemplate;

    public DonEventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publishDonationReceived(Don don) {
        try {
            Map<String, Object> payload = new HashMap<>();
            payload.put("donId", don.getId());
            payload.put("offreId", don.getOffreId());
            payload.put("associationId", don.getAssociation() != null ? don.getAssociation().getId() : null);
            payload.put("quantite", don.getQuantite());
            payload.put("statut", don.getStatut() != null ? don.getStatut().name() : null);
            payload.put("dateDemande", don.getDateDemande() != null ? don.getDateDemande().toString() : null);
            payload.put("dateEvenement", java.time.LocalDateTime.now().toString());

            rabbitTemplate.convertAndSend("", ROUTING_KEY, payload);
            logger.info("Événement donation.received publié pour don id={}", don.getId());
        } catch (Exception e) {
            logger.error("Échec publication donation.received: {}", e.getMessage());
        }
    }

    /**
     * Publie un changement de statut d'un don (accepté, refusé, reçu...).
     */
    public void publishDonationStatusChanged(Don don, StatutDon ancienStatut) {
        try {
            Map<String, Object> payload = new HashMap<>();
            payload.put("donId", don.getId());
            payload.put("offreId", don.getOffreId());
            payload.put("associationId", don.getAssociation() != null ? don.getAssociation().getId() : null);
            payload.put("quantite", don.getQuantite());
            payload.put("ancienStatut", ancienStatut != null ? ancienStatut.name() : null);
            payload.put("nouveauStatut", don.getStatut() != null ? don.getStatut().name() : null);
            payload.put("dateChangement", java.time.LocalDateTime.now().toString());

            rabbitTemplate.convertAndSend("", "donation.status.changed", payload);
            logger.info("Événement donation.status.changed publié pour don id={} ({} -> {})",
                    don.getId(), ancienStatut, don.getStatut());
        } catch (Exception e) {
            logger.error("Échec publication donation.status.changed: {}", e.getMessage());
        }
    }
}
