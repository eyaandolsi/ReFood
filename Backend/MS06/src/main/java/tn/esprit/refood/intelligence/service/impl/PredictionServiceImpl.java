package tn.esprit.refood.intelligence.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import tn.esprit.refood.intelligence.dto.MLPredictionRequest;
import tn.esprit.refood.intelligence.dto.MLPredictionResponse;
import tn.esprit.refood.intelligence.dto.SemaineDTO;
import tn.esprit.refood.intelligence.entity.HistoryRecord;
import tn.esprit.refood.intelligence.entity.SurplusPrediction;
import tn.esprit.refood.intelligence.repository.HistoryRecordRepository;
import tn.esprit.refood.intelligence.repository.SurplusPredictionRepository;
import tn.esprit.refood.intelligence.service.PredictionService;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.*;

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

    /** Nombre de semaines d'historique utilisées, et surplus à partir duquel on prévient. */
    private static final int SEMAINES = 8;
    private static final int SEUIL_ALERTE = 10;

    @Override
    public SurplusPrediction generatePrediction(String merchantId, String category, LocalDate forDate) {
        // Quantités proposées par ce commerçant dans cette catégorie, semaine par semaine.
        // La semaine en cours n'est pas finie : on ne la compte pas, sinon elle fausserait la tendance.
        LocalDate cetteSemaine = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        List<Integer> semaines = getHistorique(merchantId).stream()
                .filter(h -> category.equalsIgnoreCase(h.categorie()) && h.semaine().isBefore(cetteSemaine))
                .map(SemaineDTO::quantite).toList();
        int moyenne = semaines.isEmpty() ? 3
                : (int) Math.round(semaines.stream().mapToInt(Integer::intValue).average().orElse(0));

        SurplusPrediction prediction = new SurplusPrediction(merchantId, category, moyenne, 0.5, forDate);
        try {
            // Appel synchrone du service Python (scikit-learn)
            MLPredictionResponse ml = webClient.post()
                    .uri("/predict/surplus")
                    .bodyValue(new MLPredictionRequest(merchantId, category, semaines.size(), moyenne, semaines))
                    .retrieve()
                    .bodyToMono(MLPredictionResponse.class)
                    .block();
            prediction.setExpectedQty(ml.getExpected_qty());
            prediction.setConfidence(ml.getConfidence());
        } catch (WebClientResponseException e) {
            // Le service Python a répondu une erreur : on garde la moyenne, avec une confiance de 50 %
        } catch (Exception e) {
            throw new RuntimeException("Erreur lors de l'appel au service ML", e);
        }
        prediction.setExplication(expliquer(semaines.size(), moyenne, prediction.getExpectedQty(), category));
        prediction.setAlerte(prediction.getExpectedQty() >= SEUIL_ALERTE && prediction.getExpectedQty() >= 1.2 * moyenne);
        return predictionRepository.save(prediction);
    }

    /** Explique la prédiction avec les chiffres réellement utilisés. */
    private String expliquer(int nbSemaines, int moyenne, int prevu, String category) {
        if (nbSemaines < 4) {
            return "Il y a moins de 4 semaines d'historique pour « " + category
                    + " » : cette estimation reste approximative.";
        }
        String tendance = prevu >= 1.2 * moyenne ? "en hausse" : prevu <= 0.8 * moyenne ? "en baisse" : "stable";
        return "Sur les " + nbSemaines + " dernières semaines, vous avez proposé en moyenne " + moyenne
                + " unités par semaine en « " + category + " ». La tendance est " + tendance
                + " : environ " + prevu + " unités attendues.";
    }

    @Override
    public List<SemaineDTO> getHistorique(String merchantId) {
        LocalDate debut = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).minusWeeks(SEMAINES);
        Map<String, Map<LocalDate, Integer>> parCategorie = new TreeMap<>();
        for (HistoryRecord r : historyRepository.findBySourceAndEventType("MS01-OFFERS", "offer.published")) {
            Map<String, Object> p = r.getPayload();
            if (p == null || !merchantId.equals(p.get("commercantId")) || p.get("categorieNom") == null
                    || !(p.get("quantite") instanceof Number quantite)) {
                continue;
            }
            LocalDate lundi = r.getReceivedAt().toLocalDate().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
            if (!lundi.isBefore(debut)) {
                parCategorie.computeIfAbsent(p.get("categorieNom").toString(), c -> new TreeMap<>())
                        .merge(lundi, quantite.intValue(), Integer::sum);
            }
        }
        List<SemaineDTO> resultat = new ArrayList<>();
        parCategorie.forEach((categorie, semaines) ->
                semaines.forEach((lundi, quantite) -> resultat.add(new SemaineDTO(lundi, categorie, quantite))));
        return resultat;
    }

    @Override
    public List<SurplusPrediction> getAlertes(String merchantId) {
        LocalDate demain = LocalDate.now().plusDays(1);
        return getHistorique(merchantId).stream().map(SemaineDTO::categorie).distinct()
                .map(categorie -> getLatestPrediction(merchantId, categorie)
                        .filter(p -> demain.equals(p.getForDate()) && p.getExplication() != null)
                        .orElseGet(() -> generatePrediction(merchantId, categorie, demain)))
                .filter(SurplusPrediction::isAlerte)
                .sorted(Comparator.comparing(SurplusPrediction::getExpectedQty).reversed())
                .toList();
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
        // Nouvelle prédiction pour chaque commerçant et chaque catégorie présents dans l'historique
        LocalDate demain = LocalDate.now().plusDays(1);
        historyRepository.findBySourceAndEventType("MS01-OFFERS", "offer.published").stream()
                .map(r -> r.getPayload() == null ? null : (String) r.getPayload().get("commercantId"))
                .filter(Objects::nonNull).distinct()
                .forEach(commercant -> getHistorique(commercant).stream().map(SemaineDTO::categorie).distinct()
                        .forEach(categorie -> generatePrediction(commercant, categorie, demain)));
    }
}
