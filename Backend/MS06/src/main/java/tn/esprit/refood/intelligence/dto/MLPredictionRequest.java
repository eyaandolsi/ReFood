package tn.esprit.refood.intelligence.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class MLPredictionRequest {
    private String merchant_id;
    private String category;
    private int historique_offres = 0;
    private int quantite_moyenne = 5;
}
