package tn.esprit.refood.intelligence.listener;

import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import tn.esprit.refood.intelligence.service.HistoryService;

import java.util.Map;

/**
 * Listener RabbitMQ pour consommer les événements des autres microservices.
 * Chaque événement est enregistré dans MongoDB : il alimente l'historique utilisé par les prédictions.
 */
@Component
public class EventListener {

    private final HistoryService historyService;

    public EventListener(HistoryService historyService) {
        this.historyService = historyService;
    }

    /**
     * Consomme les événements offer.published de MS01.
     */
    @RabbitListener(queues = "offer.published")
    public void handleOfferPublished(Map<String, Object> payload) {
        historyService.recordEvent("MS01-OFFERS", "offer.published", payload);
    }

    /**
     * Consomme les événements donation.received de MS04.
     */
    @RabbitListener(queues = "donation.received")
    public void handleDonationReceived(Map<String, Object> payload) {
        historyService.recordEvent("MS04-DONATIONS", "donation.received", payload);
    }

    /**
     * Consomme les événements article.published de MS02.
     */
    @RabbitListener(queues = "article.published")
    public void handleArticlePublished(Map<String, Object> payload) {
        historyService.recordEvent("MS02-ARTICLES", "article.published", payload);
    }

    /**
     * Consomme les événements event.created de MS03.
     */
    @RabbitListener(queues = "event.created")
    public void handleEventCreated(Map<String, Object> payload) {
        historyService.recordEvent("MS03-EVENTS", "event.created", payload);
    }

    /**
     * Consomme les événements recipe.created de MS05.
     */
    @RabbitListener(queues = "recipe.created")
    public void handleRecipeCreated(Map<String, Object> payload) {
        historyService.recordEvent("MS05-RECIPES", "recipe.created", payload);
    }

    /**
     * Consomme les changements de statut d'offres de MS01.
     */
    @RabbitListener(queues = "offer.status.changed")
    public void handleOfferStatusChanged(Map<String, Object> payload) {
        historyService.recordEvent("MS01-OFFERS", "offer.status.changed", payload);
    }

    /**
     * Consomme les changements de statut de dons de MS04.
     */
    @RabbitListener(queues = "donation.status.changed")
    public void handleDonationStatusChanged(Map<String, Object> payload) {
        historyService.recordEvent("MS04-DONATIONS", "donation.status.changed", payload);
    }

    /**
     * Consomme les changements de statut d'événements de MS03.
     */
    @RabbitListener(queues = "event.status.changed")
    public void handleEventStatusChanged(Map<String, Object> payload) {
        historyService.recordEvent("MS03-EVENTS", "event.status.changed", payload);
    }

    /**
     * Consomme les archivages d'articles de MS02.
     */
    @RabbitListener(queues = "article.archived")
    public void handleArticleArchived(Map<String, Object> payload) {
        historyService.recordEvent("MS02-ARTICLES", "article.archived", payload);
    }

    /**
     * Consomme les événements recipe.sold de MS05 (recette mise en vente).
     * Contient recetteId + offreId : permet à MS06 de corréler recette et offre
     * pour les recommandations ML (offres de recettes dans le catalogue).
     */
    @RabbitListener(queues = "recipe.sold")
    public void handleRecipeSold(Map<String, Object> payload) {
        historyService.recordEvent("MS05-RECIPES", "recipe.sold", payload);
    }
}
