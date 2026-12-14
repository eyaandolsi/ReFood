package tn.esprit.refood.intelligence.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * Enregistrement d'un événement consommé depuis les autres microservices.
 * Stocké dans MongoDB pour alimenter l'historique d'analyse.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "history_records")
public class HistoryRecord {

    @Id
    private String id;

    /**
     * Source de l'événement : MS01-OFFERS, MS04-DONATIONS, MS02-ARTICLES, MS03-EVENTS
     */
    private String source;

    /**
     * Type d'événement : offer.published, donation.received, article.published, event.created
     */
    private String eventType;

    /**
     * Payload JSON complet de l'événement (données brutes)
     */
    private Map<String, Object> payload;

    /**
     * Timestamp de réception du message par MS06
     */
    private LocalDateTime receivedAt;

    public HistoryRecord(String source, String eventType, Map<String, Object> payload) {
        this.source = source;
        this.eventType = eventType;
        this.payload = payload;
        this.receivedAt = LocalDateTime.now();
    }
}
