package tn.esprit.refood.intelligence.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Mono;
import tn.esprit.refood.intelligence.dto.MLPredictionRequest;
import tn.esprit.refood.intelligence.dto.MLPredictionResponse;
import tn.esprit.refood.intelligence.entity.HistoryRecord;
import tn.esprit.refood.intelligence.entity.SurplusPrediction;
import tn.esprit.refood.intelligence.repository.HistoryRecordRepository;
import tn.esprit.refood.intelligence.repository.SurplusPredictionRepository;
import tn.esprit.refood.intelligence.service.PredictionService;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Implémentation du service de prédiction.
 * Appelle le service Python ML (FastAPI) pour générer les prédictions.
 */
@Service
public class PredictionServiceImpl implements PredictionService {

    private final SurplusPredictionRepository predictionRepository;
    private final HistoryRecordRepository historyRepository;
    private final WebClient webClient;

    public PredictionServiceImpl(SurplusPredictionRepository predictionRepository,
                                  HistoryRecordRepository historyRepository,
                                  WebClient webClient) {
        this.predictionRepository = predictionRepository;
        this.historyRepository = historyRepository;
        this.webClient = webClient;
    }

    @Override
    public SurplusPrediction generatePrediction(String merchantId, String category, LocalDate forDate) {
        // Compter l'historique d'offres pour ce commerçant
        List<HistoryRecord> records = historyRepository.findBySourceAndEventType("MS01-OFFERS", "offer.published");
        int historiqueOffres = records.size();
        int quantiteMoyenne = historiqueOffres > 0 ? 5 : 3;  // Valeur par défaut

        // Appeler le service Python ML
        MLPredictionRequest request = new MLPredictionRequest(
                merchantId, category, historiqueOffres, quantiteMoyenne
        );

        try {
            MLPredictionResponse mlResponse = webClient.post()
                    .uri("/predict/surplus")
                    .bodyValue(request)
                    .retrieve()
                    .bodyToMono(MLPredictionResponse.class)
                    .block();

            // Convertir la réponse ML en entité SurplusPrediction
            SurplusPrediction prediction = new SurplusPrediction();
            prediction.setMerchantId(mlResponse.getMerchant_id());
            prediction.setCategory(mlResponse.getCategory());
            prediction.setExpectedQty(mlResponse.getExpected_qty());
            prediction.setConfidence(mlResponse.getConfidence());
            prediction.setForDate(mlResponse.getForDate() != null ? mlResponse.getForDate() : forDate);
            prediction.setGeneratedAt(mlResponse.getGeneratedAt() != null ? mlResponse.getGeneratedAt() : java.time.LocalDateTime.now());

            return predictionRepository.save(prediction);

        } catch (WebClientResponseException e) {
            // Fallback si le service Python n'est pas disponible
            SurplusPrediction fallback = new SurplusPrediction(merchantId, category, 5, 0.5, forDate);
            return predictionRepository.save(fallback);
        } catch (Exception e) {
            throw new RuntimeException("Erreur lors de l'appel au service ML", e);
        }
    }

    @Override
    public Optional<SurplusPrediction> getLatestPrediction(String merchantId, String category) {
        return predictionRepository.findFirstByMerchantIdAndCategoryOrderByGeneratedAtDesc(merchantId, category);
    }

    @Override
    public List<SurplusPrediction> getPredictionsByMerchant(String merchantId) {
        return predictionRepository.findByMerchantId(merchantId);
    }

    @Override
    public List<SurplusPrediction> getReliablePredictions() {
        return predictionRepository.findByConfidenceGreaterThanEqual(0.7);
    }

    @Override
    public void refreshAnalysis() {
        // Analyse complète : générer des prédictions via le service Python
        LocalDate tomorrow = LocalDate.now().plusDays(1);

        String[] categories = {"Fruits et légumes", "Boulangerie", "Produits laitiers"};
        for (String category : categories) {
            generatePrediction("merchant-1", category, tomorrow);
        }
    }
}
