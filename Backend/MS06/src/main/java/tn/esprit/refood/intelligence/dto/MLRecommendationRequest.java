package tn.esprit.refood.intelligence.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class MLRecommendationRequest {
    private String offer_category;
    private String merchant_id;
}
