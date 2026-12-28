package tn.esprit.refood.offers.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import tn.esprit.refood.offers.entity.Offre;

import java.util.HashMap;
import java.util.Map;

/**
 * Publisher d'événements RabbitMQ vers MS06 (Food Intelligence).
 * Publie offer.published après la création d'une offre.
 */
@Service
public class OfferEventPublisher {

    private static final Logger logger = LoggerFactory.getLogger(OfferEventPublisher.class);
    private static final String EXCHANGE = "";
    private static final String ROUTING_KEY = "offer.published";
    private static final String STATUS_ROUTING_KEY = "offer.status.changed";

    private final RabbitTemplate rabbitTemplate;

    public OfferEventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publishOfferPublished(Offre offre) {
        try {
            Map<String, Object> payload = new HashMap<>();
            payload.put("offreId", offre.getId());
            payload.put("titre", offre.getTitre());
            payload.put("quantite", offre.getQuantite());
            payload.put("typeOffre", offre.getTypeOffre() != null ? offre.getTypeOffre().name() : null);
            payload.put("statutOffre", offre.getStatutOffre() != null ? offre.getStatutOffre().name() : null);
            payload.put("categorie", offre.getCategorie() != null ? offre.getCategorie().getId() : null);
            payload.put("categorieNom", offre.getCategorie() != null ? offre.getCategorie().getNom() : null);
            payload.put("commercantId", offre.getCommercantId());
            payload.put("datePublication", java.time.LocalDateTime.now().toString());

            rabbitTemplate.convertAndSend(EXCHANGE, ROUTING_KEY, payload);
            logger.info("Événement offer.published publié pour offre id={}", offre.getId());
        } catch (Exception e) {
            // Ne pas faire échouer la création de l'offre si RabbitMQ est down
            logger.error("Échec publication offer.published: {}", e.getMessage());
        }
    }

    /**
     * Publie un changement de statut d'offre (réservation, annulation, expiration...).
     */
    public void publishOfferStatusChanged(Offre offre, tn.esprit.refood.offers.entity.StatutOffre ancienStatut) {
        try {
            Map<String, Object> payload = new HashMap<>();
            payload.put("offreId", offre.getId());
            payload.put("titre", offre.getTitre());
            payload.put("quantite", offre.getQuantite());
            payload.put("ancienStatut", ancienStatut != null ? ancienStatut.name() : null);
            payload.put("nouveauStatut", offre.getStatutOffre() != null ? offre.getStatutOffre().name() : null);
            payload.put("dateChangement", java.time.LocalDateTime.now().toString());

            rabbitTemplate.convertAndSend(EXCHANGE, STATUS_ROUTING_KEY, payload);
            logger.info("Événement offer.status.changed publié pour offre id={} ({} -> {})",
                    offre.getId(), ancienStatut, offre.getStatutOffre());
        } catch (Exception e) {
            logger.error("Échec publication offer.status.changed: {}", e.getMessage());
        }
    }
}
