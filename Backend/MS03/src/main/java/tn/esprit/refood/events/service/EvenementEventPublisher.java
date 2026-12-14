package tn.esprit.refood.events.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import tn.esprit.refood.events.domain.Evenement;

import java.util.HashMap;
import java.util.Map;

/**
 * Publisher d'événements RabbitMQ vers MS06 (Food Intelligence).
 */
@Service
public class EvenementEventPublisher {

    private static final Logger logger = LoggerFactory.getLogger(EvenementEventPublisher.class);
    private static final String ROUTING_KEY = "event.created";

    private final RabbitTemplate rabbitTemplate;

    public EvenementEventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publishEventCreated(Evenement evenement) {
        try {
            Map<String, Object> payload = new HashMap<>();
            payload.put("evenementId", evenement.getId());
            payload.put("titre", evenement.getTitre());
            payload.put("type", evenement.getType() != null ? evenement.getType().name() : null);
            payload.put("associationId", evenement.getAssociationId());
            payload.put("statut", evenement.getStatut() != null ? evenement.getStatut().name() : null);
            payload.put("dateCreation", java.time.LocalDateTime.now().toString());

            rabbitTemplate.convertAndSend("", ROUTING_KEY, payload);
            logger.info("Événement event.created publié pour événement id={}", evenement.getId());
        } catch (Exception e) {
            logger.error("Échec publication event.created: {}", e.getMessage());
        }
    }

    /**
     * Publie un changement de statut d'événement (publier, annuler, clôturer).
     */
    public void publishEventStatusChanged(Evenement evenement, String ancienStatut) {
        try {
            Map<String, Object> payload = new HashMap<>();
            payload.put("evenementId", evenement.getId());
            payload.put("titre", evenement.getTitre());
            payload.put("type", evenement.getType() != null ? evenement.getType().name() : null);
            payload.put("associationId", evenement.getAssociationId());
            payload.put("ancienStatut", ancienStatut);
            payload.put("nouveauStatut", evenement.getStatut() != null ? evenement.getStatut().name() : null);
            payload.put("dateChangement", java.time.LocalDateTime.now().toString());

            rabbitTemplate.convertAndSend("", "event.status.changed", payload);
            logger.info("Événement event.status.changed publié pour événement id={} ({} -> {})",
                    evenement.getId(), ancienStatut, evenement.getStatut());
        } catch (Exception e) {
            logger.error("Échec publication event.status.changed: {}", e.getMessage());
        }
    }
}
