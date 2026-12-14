package tn.esprit.refood.intelligence.config;

import org.springframework.amqp.core.Queue;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration RabbitMQ pour MS06.
 * Placeholder : RabbitMQ doit être démarré via docker-compose.
 */
@Configuration
public class RabbitMQConfig {

    /**
     * Convertisseur de messages JSON.
     */
    @Bean
    public MessageConverter messageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    /**
     * Template RabbitMQ avec convertisseur JSON.
     */
    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(messageConverter());
        return template;
    }

    /**
     * Queues pour les événements consommés par MS06.
     */
    @Bean
    public Queue offerPublishedQueue() {
        return new Queue("offer.published", true);
    }

    @Bean
    public Queue donationReceivedQueue() {
        return new Queue("donation.received", true);
    }

    @Bean
    public Queue articlePublishedQueue() {
        return new Queue("article.published", true);
    }

    @Bean
    public Queue eventCreatedQueue() {
        return new Queue("event.created", true);
    }

    @Bean
    public Queue recipeCreatedQueue() {
        return new Queue("recipe.created", true);
    }

    @Bean
    public Queue offerStatusChangedQueue() {
        return new Queue("offer.status.changed", true);
    }

    @Bean
    public Queue donationStatusChangedQueue() {
        return new Queue("donation.status.changed", true);
    }

    @Bean
    public Queue eventStatusChangedQueue() {
        return new Queue("event.status.changed", true);
    }

    @Bean
    public Queue articleArchivedQueue() {
        return new Queue("article.archived", true);
    }

    /**
     * Queue pour les recettes mises en vente (lien recette ↔ offre MS01).
     */
    @Bean
    public Queue recipeSoldQueue() {
        return new Queue("recipe.sold", true);
    }
}
