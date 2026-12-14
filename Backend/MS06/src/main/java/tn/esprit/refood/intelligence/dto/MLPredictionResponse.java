package tn.esprit.refood.intelligence.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class MLPredictionResponse {
    private String merchant_id;
    private String category;
    private int expected_qty;
    private double confidence;
    @JsonProperty("for_date")
    private LocalDate forDate;
    @JsonProperty("generated_at")
    private LocalDateTime generatedAt;
}
