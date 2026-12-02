package tn.esprit.refood.intelligence.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * Recommandation d'association compatible pour une offre.
 * Score basé sur la proximité géographique, la catégorie et l'historique.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "association_recommendations")
public class AssociationRecommendation {

    @Id
    private String id;

    /**
     * Identifiant de l'association recommandée
     */
    private String associationId;

    /**
     * Catégorie d'offre pour laquelle cette association est recommandée
     */
    private String offerCategory;

    /**
     * Score de compatibilité (0.0 à 1.0), plus haut = meilleur match
     */
    private Double score;

    public AssociationRecommendation(String associationId, String offerCategory, Double score) {
        this.associationId = associationId;
        this.offerCategory = offerCategory;
        this.score = score;
    }
}
