package tn.esprit.refood.recipes.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import tn.esprit.refood.recipes.model.Recette;

import java.util.HashMap;
import java.util.Map;

/**
 * Publisher d'événements RabbitMQ vers MS06 (Food Intelligence).
 */
@Service
public class RecetteEventPublisher {

    private static final Logger logger = LoggerFactory.getLogger(RecetteEventPublisher.class);
    private static final String ROUTING_KEY = "recipe.created";

    private final RabbitTemplate rabbitTemplate;

    public RecetteEventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publishRecipeCreated(Recette recette) {
        try {
            Map<String, Object> payload = new HashMap<>();
            payload.put("recetteId", recette.getId());
            payload.put("titre", recette.getTitre());
            payload.put("difficulte", recette.getDifficulte() != null ? recette.getDifficulte().name() : null);
            payload.put("tempsPreparation", recette.getTempsPreparation());
            payload.put("dateCreation", java.time.LocalDateTime.now().toString());

            rabbitTemplate.convertAndSend("", ROUTING_KEY, payload);
            logger.info("Événement recipe.created publié pour recette id={}", recette.getId());
        } catch (Exception e) {
            logger.error("Échec publication recipe.created: {}", e.getMessage());
        }
    }
}
