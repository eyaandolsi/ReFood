package tn.esprit.refood.intelligence.dto;

import java.util.List;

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
    /** Quantité proposée chaque semaine, de la plus ancienne à la plus récente. */
    private List<Integer> historique = List.of();
}
