package tn.esprit.refood.intelligence.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class MLRecommendationResponse {
    private String association_id;
    private String offer_category;
    private double score;
}
