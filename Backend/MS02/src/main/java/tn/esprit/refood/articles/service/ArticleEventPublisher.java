package tn.esprit.refood.articles.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import tn.esprit.refood.articles.entity.Article;

import java.util.HashMap;
import java.util.Map;

/**
 * Publisher d'événements RabbitMQ vers MS06 (Food Intelligence).
 */
@Service
public class ArticleEventPublisher {

    private static final Logger logger = LoggerFactory.getLogger(ArticleEventPublisher.class);
    private static final String ROUTING_KEY = "article.published";

    private final RabbitTemplate rabbitTemplate;

    public ArticleEventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publishArticlePublished(Article article) {
        try {
            Map<String, Object> payload = new HashMap<>();
            payload.put("articleId", article.getId());
            payload.put("titre", article.getTitre());
            payload.put("statut", article.getStatut() != null ? article.getStatut().name() : null);
            payload.put("auteurId", article.getAuteurId());
            payload.put("categorieId", article.getCategorie() != null ? article.getCategorie().getId() : null);
            payload.put("datePublication", java.time.LocalDateTime.now().toString());

            rabbitTemplate.convertAndSend("", ROUTING_KEY, payload);
            logger.info("Événement article.published publié pour article id={}", article.getId());
        } catch (Exception e) {
            logger.error("Échec publication article.published: {}", e.getMessage());
        }
    }

    /**
     * Publie l'archivage d'un article (PUBLIE -> ARCHIVE).
     */
    public void publishArticleArchived(Article article) {
        try {
            Map<String, Object> payload = new HashMap<>();
            payload.put("articleId", article.getId());
            payload.put("titre", article.getTitre());
            payload.put("ancienStatut", "PUBLIE");
            payload.put("nouveauStatut", article.getStatut() != null ? article.getStatut().name() : null);
            payload.put("auteurId", article.getAuteurId());
            payload.put("dateChangement", java.time.LocalDateTime.now().toString());

            rabbitTemplate.convertAndSend("", "article.archived", payload);
            logger.info("Événement article.archived publié pour article id={}", article.getId());
        } catch (Exception e) {
            logger.error("Échec publication article.archived: {}", e.getMessage());
        }
    }
}
