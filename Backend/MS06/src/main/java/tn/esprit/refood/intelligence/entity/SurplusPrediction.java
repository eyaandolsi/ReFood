package tn.esprit.refood.intelligence.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Prédiction de surplus pour un commerçant et une catégorie donnée.
 * Générée par analyse de l'historique MongoDB.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "surplus_predictions")
public class SurplusPrediction {

    @Id
    private String id;

    /**
     * Identifiant du commerçant (merchant) concerné
     */
    private String merchantId;

    /**
     * Catégorie de produits concernée (ex: Fruits et légumes)
     */
    private String category;

    /**
     * Quantité prévue de surplus
     */
    private Integer expectedQty;

    /**
     * Score de confiance de la prédiction (0.0 à 1.0)
     */
    private Double confidence;

    /**
     * Date pour laquelle la prédiction est faite
     */
    private LocalDate forDate;

    /**
     * Timestamp de génération de la prédiction
     */
    private LocalDateTime generatedAt;

    /**
     * Phrase simple qui explique d'où vient la prédiction
     */
    private String explication;

    /**
     * Vrai si le surplus prévu est élevé : il faut prévenir les associations à l'avance
     */
    private boolean alerte;

    /**
     * Méthode métier : prédiction fiable si confidence >= 0.7
     */
    public boolean isReliable() {
        return confidence != null && confidence >= 0.7;
    }

    public SurplusPrediction(String merchantId, String category, Integer expectedQty, Double confidence, LocalDate forDate) {
        this.merchantId = merchantId;
        this.category = category;
        this.expectedQty = expectedQty;
        this.confidence = confidence;
        this.forDate = forDate;
        this.generatedAt = LocalDateTime.now();
    }
}
